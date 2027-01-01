package com.screenless

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock

/** Bank apps refuse to work while an accessibility service from outside the store is on. */
object Banks {
    /** Exact names, each one checked on Google Play. */
    private val BANKS = setOf(
        "br.com.bancobmg.bancodigital",
        "br.com.bancopan.cartoes",
        "br.com.banrisul",
        "br.com.bb.android",
        "br.com.bradesco.next",
        "br.com.brb.digitalflamengo",
        "br.com.digio",
        "br.com.digio.uber",
        "br.com.gabba.Caixa",
        "br.com.intermedium",
        "br.com.neon",
        "br.com.rico.mobile",
        "br.com.sicoobnet",
        "br.com.sicredi.app",
        "br.com.sicredimobi.smart",
        "br.com.uol.ps.myaccount",
        "br.com.xp.carteira",
        "br.gov.caixa.fgts.trabalhador",
        "br.gov.caixa.tem",
        "com.bradesco",
        "com.btg.pactual.banking",
        "com.btg.pactual.digital.mobile",
        "com.c6bank.app",
        "com.itau",
        "com.itau.empresas",
        "com.itau.pers",
        "com.mercadopago.wallet",
        "com.nu.production",
        "com.paypal.android.p2pmobile",
        "com.picpay",
        "com.revolut.revolut",
        "com.santander.app",
        "com.transferwise.android",
        "de.number26.android",
        "io.cloudwalk.infinitepaydash",
    )

    /** Screens that open over an app without the person leaving it. */
    private val OVER = setOf("android", "com.android.systemui", "com.android.permissioncontroller",
        "com.google.android.permissioncontroller", "com.google.android.gms")

    fun contains(pkg: String) = pkg in BANKS

    /** The app in front after these were opened, in order. */
    fun front(before: String, opened: List<String>) = opened.lastOrNull { it !in OVER } ?: before
}

/**
 * Turns accessibility really off while a bank is open and back on when the person leaves it.
 * Meanwhile, Android's usage events tell which app is in front. It reads nothing from the bank.
 */
class BankPause : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val policy by lazy { Policy(this) }
    private val keeper by lazy { Keeper(this) }
    private var bank = ""
    private var front = ""
    private var readUntil = 0L
    private var tickAt = 0L

    private val tick = object : Runnable {
        override fun run() {
            front = Banks.front(front, opened())
            val now = SystemClock.elapsedRealtime()
            if (getSystemService(PowerManager::class.java).isInteractive && policy.limits.current(bank) != null) {
                policy.limits.add(bank, (now - tickAt).coerceAtMost(3_000))
            }
            tickAt = now
            // A rule on the bank itself still counts: accessibility comes back and blocks it
            if (front != bank || policy.reason(bank) != null || Exit(this@BankPause).released()) finish()
            else handler.postDelayed(this, 700)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTICE, notice(intent?.getStringExtra(BANK)))
        handler.removeCallbacksAndMessages(null)
        // Android closed the app and opened it again: does not know what is in front, so protects
        bank = intent?.getStringExtra(BANK) ?: run { finish(); return START_NOT_STICKY }
        front = bank
        readUntil = System.currentTimeMillis()
        tickAt = SystemClock.elapsedRealtime()
        active = true
        BlockerService.turnOff()
        handler.postDelayed(tick, 700)
        return START_STICKY
    }

    private fun opened(): List<String> {
        val now = System.currentTimeMillis()
        // Events may arrive late: reads the last seconds again, but never from before the bank opened
        val events = getSystemService(UsageStatsManager::class.java).queryEvents(readUntil, now) ?: return emptyList()
        val event = UsageEvents.Event()
        val found = mutableListOf<String>()
        while (events.getNextEvent(event)) {
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) event.packageName?.let(found::add)
        }
        return found
    }

    private fun finish() {
        handler.removeCallbacksAndMessages(null)
        active = false
        keeper.resume()
        // Stays until Android starts the service again, so that it does not close the app first
        handler.postDelayed({ if (!active) stopSelf() }, 3_000)
    }

    private fun notice(pkg: String?): Notification {
        val texts = localized()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, texts.getString(R.string.channel_banks), NotificationManager.IMPORTANCE_LOW))
        val name = pkg?.let { runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(it, 0)) }.getOrNull() }
        return Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle(texts.getString(R.string.bank_title, name ?: "ScreenLess"))
            .setContentText(texts.getString(R.string.bank_text)).build()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (active) { active = false; keeper.resume() }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val BANK = "bank"
        private const val CHANNEL = "banks"
        private const val NOTICE = 4

        /** Accessibility is off on purpose. Lost if Android closes the app: then it is turned back on. */
        @Volatile var active = false
            private set

        /** Only when the app can turn accessibility back on by itself: otherwise the blocks would stay off. */
        fun start(context: Context, pkg: String): Boolean {
            if (active || !Banks.contains(pkg) || !Keeper(context).canRestart() || !Permissions(context).usage()) return false
            // Android may refuse to start it from the background: then nothing is turned off
            return runCatching { context.startForegroundService(Intent(context, BankPause::class.java).putExtra(BANK, pkg)) }.isSuccess
        }
    }
}
