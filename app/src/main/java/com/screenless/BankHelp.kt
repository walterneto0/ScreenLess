package com.screenless

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock

object BankHint {
    private const val QUICK = 15_000L

    /** Nobody finishes anything in a bank this fast: it probably refused to work and closed. */
    fun closedByItself(openedAt: Long, leftAt: Long) = leftAt - openedAt in 0..QUICK

    /** At most once a day. A clock set back does not silence it. */
    fun mayTell(toldAt: Long, now: Long) = now - toldAt !in 0 until Rules.DAY
}

/** Without what BankPause needs, a bank may close by itself: tells which option solves it. */
class BankHelp(private val context: Context) {
    private val state = context.getSharedPreferences("bank_help", Context.MODE_PRIVATE)
    private var bank = ""
    private var openedAt = 0L

    private fun ready() = Keeper(context).canRestart() && Permissions(context).usage()

    fun opened(pkg: String) {
        if (pkg == bank || !Banks.contains(pkg) || ready()) return
        bank = pkg
        openedAt = SystemClock.elapsedRealtime()
    }

    /** Called often with the app in front. */
    fun front(pkg: String) {
        if (bank.isEmpty() || Banks.front(bank, listOf(pkg)) == bank) return
        val left = bank
        bank = ""
        if (BankHint.closedByItself(openedAt, SystemClock.elapsedRealtime()) && !ready()) tell(left)
    }

    /** ScreenLess itself closed it. */
    fun blocked() { bank = "" }

    /** Name of the bank that closed, while what it needs is still missing. */
    fun waiting(): String? = state.getString(CLOSED, null)?.takeIf { !ready() }?.let(::name)

    private fun name(pkg: String) =
        runCatching { context.packageManager.run { getApplicationLabel(getApplicationInfo(pkg, 0)).toString() } }.getOrNull()

    private fun tell(pkg: String) {
        state.edit().putString(CLOSED, pkg).apply()
        val now = System.currentTimeMillis()
        if (!BankHint.mayTell(state.getLong(TOLD, 0), now)) return
        state.edit().putLong(TOLD, now).apply()
        val texts = context.localized()
        val restart = !Keeper(context).canRestart()
        val text = texts.getString(R.string.bank_closed_text, texts.getString(if (restart) R.string.restart else R.string.usage_access))
        val open = PendingIntent.getActivity(context, NOTICE, Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.SCREEN, if (restart) SETUP else SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notices = context.getSystemService(NotificationManager::class.java)
        // High: it has to be seen at the moment the bank closes
        notices.createNotificationChannel(
            NotificationChannel(CHANNEL, texts.getString(R.string.needs_setup), NotificationManager.IMPORTANCE_HIGH))
        notices.notify(NOTICE, Notification.Builder(context, CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle(texts.getString(R.string.bank_closed_title, name(pkg) ?: pkg)).setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text)).setContentIntent(open).setAutoCancel(true).build())
    }

    private companion object {
        const val CHANNEL = "setup_help"
        const val NOTICE = 6
        const val CLOSED = "closed"
        const val TOLD = "told"
    }
}
