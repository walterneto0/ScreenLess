package com.screenless

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import org.bouncycastle.asn1.ASN1Integer
import org.bouncycastle.asn1.DERBitString
import org.bouncycastle.asn1.DERNull
import org.bouncycastle.asn1.DERSequence
import org.bouncycastle.asn1.pkcs.PKCSObjectIdentifiers
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.AlgorithmIdentifier
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo
import org.bouncycastle.asn1.x509.Time
import org.bouncycastle.asn1.x509.V3TBSCertificateGenerator
import java.net.ConnectException
import java.net.InetAddress
import java.net.NetworkInterface
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.util.Date
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

enum class SetupStep { Idle, Waiting, Code, Working, Wrong, Refused, Done }

/** The key Android asks for when pairing. Only in memory: once the app closes, nobody can use this pairing again. */
object SetupKey {
    fun pair(): KeyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()

    /** Self-signed, valid for one day: Android only reads the key inside it. */
    fun certificate(keys: KeyPair, now: Long): Certificate {
        val algorithm = AlgorithmIdentifier(PKCSObjectIdentifiers.sha256WithRSAEncryption, DERNull.INSTANCE)
        val name = X500Name("CN=ScreenLess")
        val body = V3TBSCertificateGenerator().apply {
            setSerialNumber(ASN1Integer(1)); setSignature(algorithm); setIssuer(name); setSubject(name)
            setStartDate(Time(Date(now - DAY))); setEndDate(Time(Date(now + DAY)))
            setSubjectPublicKeyInfo(SubjectPublicKeyInfo.getInstance(keys.public.encoded))
        }.generateTBSCertificate()
        val signature = Signature.getInstance("SHA256withRSA").run { initSign(keys.private); update(body.encoded); sign() }
        val whole = DERSequence(arrayOf(body, algorithm, DERBitString(signature)))
        return CertificateFactory.getInstance("X.509").generateCertificate(whole.encoded.inputStream())
    }

    private const val DAY = 86_400_000L
}

/** The 6 digits, however the keyboard wrote them. null: not a code. */
fun pairingCode(typed: String) = typed.filter { !it.isWhitespace() && it != '-' }
    .takeIf { it.length == 6 && it.all(Char::isDigit) }?.map { it.digitToInt() }?.joinToString("")

private class Adb : AbsAdbConnectionManager() {
    private val keys = SetupKey.pair()
    private val certificate = SetupKey.certificate(keys, System.currentTimeMillis())
    init { setApi(Build.VERSION.SDK_INT) }
    override fun getPrivateKey() = keys.private
    override fun getCertificate() = certificate
    override fun getDeviceName() = "ScreenLess"
}

/**
 * Grants, without a computer, what lets ScreenLess turn accessibility back on: talks to this same phone through
 * Android's wireless debugging. Runs two fixed commands, then turns wireless debugging off.
 */
class PhoneSetup : Service() {
    private val nsd by lazy { getSystemService(NsdManager::class.java) }
    private val notices by lazy { getSystemService(NotificationManager::class.java) }
    private val main = Handler(Looper.getMainLooper())
    private val work = Executors.newSingleThreadExecutor()
    private val searches = mutableListOf<NsdManager.DiscoveryListener>()
    @Volatile private var pairing: NsdServiceInfo? = null
    @Volatile private var connection: NsdServiceInfo? = null
    private var paired = false
    private val adb by lazy { Adb() }
    private val timeout = Runnable { stop() }
    private val reminder by lazy { DebugReminder(this) }
    private val inside by lazy { SystemScreens(this).settings() + packageName }
    private var front = ""
    private var readFrom = 0L
    private var awayAt = 0L

    /** Also tells what to do next in the notification, and notices when the person gives up. */
    private val follow = object : Runnable {
        override fun run() {
            if (step == SetupStep.Waiting && reminder.on() != debugging) show(SetupStep.Waiting)
            val now = System.currentTimeMillis()
            // Events may arrive late: reads the last seconds again
            front = Banks.front(front, UsageReader.opened(this@PhoneSetup, maxOf(readFrom, now - 15_000), now))
            if (front.isEmpty() || front in inside) {
                if (awayAt != 0L) reminder.returned()
                awayAt = 0
            } else {
                if (awayAt == 0L) awayAt = now
                if (now - awayAt >= 3_000) reminder.left()
            }
            main.postDelayed(this, 1_500)
        }
    }
    private var debugging = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        running = true
        startForeground(NOTICE, notice())
        // Checked again here: the Wi-Fi may have changed since the screen asked
        if (intent?.action == START && !Restart.safe(WifiReader(this).now(), RestartProgress.trust)) { stop(); return START_NOT_STICKY }
        if (readFrom == 0L) { readFrom = System.currentTimeMillis(); main.post(follow) }
        when (intent?.action) {
            CODE -> code(RemoteInput.getResultsFromIntent(intent)?.getCharSequence(CODE)?.toString().orEmpty())
            RETRY -> if (paired) work.execute { grant() } else search()
            null -> stop()
            else -> search()
        }
        // Without the person looking at it, does not wait forever
        main.removeCallbacks(timeout)
        main.postDelayed(timeout, 10 * 60_000L)
        return START_NOT_STICKY
    }

    private fun search() {
        if (searches.isEmpty()) {
            look("_adb-tls-pairing._tcp") { service ->
                pairing = service
                if (service == null) { if (step == SetupStep.Code) show(SetupStep.Waiting) } else if (step != SetupStep.Working) show(SetupStep.Code)
            }
            look("_adb-tls-connect._tcp") { connection = it }
        }
        show(if (pairing != null) SetupStep.Code else SetupStep.Waiting)
    }

    /** changed: what this phone offers now, or null when it closes. */
    private fun look(type: String, changed: (NsdServiceInfo?) -> Unit) {
        val listener = object : NsdManager.DiscoveryListener {
            private var name: String? = null
            override fun onServiceFound(service: NsdServiceInfo) {
                thread { if (retry(5) { port(service) } != null) main.post { if (searches.isNotEmpty()) { name = service.serviceName; changed(service) } } }
            }
            override fun onServiceLost(service: NsdServiceInfo) {
                main.post { if (service.serviceName == name) { name = null; changed(null) } }
            }
            override fun onDiscoveryStarted(type: String) {}
            override fun onDiscoveryStopped(type: String) {}
            override fun onStartDiscoveryFailed(type: String, code: Int) { main.post { show(SetupStep.Wrong) } }
            override fun onStopDiscoveryFailed(type: String, code: Int) {}
        }
        searches += listener
        nsd.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener)
    }

    /** Its port now. null: not answered, or it is another phone on the same Wi-Fi. */
    private fun port(service: NsdServiceInfo): Int? {
        val answer = CompletableFuture<Int?>()
        @Suppress("DEPRECATION") // The replacement does not exist on Android 11
        // Android resolves one at a time
        synchronized(nsd) {
            nsd.resolveService(service, object : NsdManager.ResolveListener {
                override fun onServiceResolved(info: NsdServiceInfo) { answer.complete(info.port.takeIf { mine(info.host) }) }
                override fun onResolveFailed(info: NsdServiceInfo, code: Int) { answer.complete(null) }
            })
            return runCatching { answer.get(2, TimeUnit.SECONDS) }.getOrNull()
        }
    }

    private fun mine(host: InetAddress?) = host != null && NetworkInterface.getNetworkInterfaces().asSequence()
        .flatMap { it.inetAddresses.asSequence() }.any { it.address.contentEquals(host.address) }

    private fun <T : Any> retry(times: Int, action: () -> T?): T? {
        repeat(times) { action()?.let { found -> return found }; Thread.sleep(500) }
        return null
    }

    /** Nobody listens there: Android may remember the port of an earlier try for a while. */
    private fun closed(error: Throwable?) = generateSequence(error) { it.cause }.any { it is ConnectException }

    private fun code(typed: String) {
        val code = pairingCode(typed)
        if (code == null || pairing == null) { show(if (pairing == null) SetupStep.Waiting else SetupStep.Code); return }
        show(SetupStep.Working)
        work.execute {
            paired = retry(20) {
                val port = pairing?.let(::port)
                val result = port?.let { runCatching { adb.pair(LOCAL, it, code) } }
                // A wrong code is not tried again: Android closes that pairing
                if (result == null || closed(result.exceptionOrNull())) null else result.getOrDefault(false)
            } ?: false
            if (paired) grant() else tell(SetupStep.Wrong)
        }
    }

    private fun grant() {
        tell(SetupStep.Working)
        // Android may also need a moment to save the key it has just accepted
        val connected = retry(20) {
            (adb.isConnected || connection?.let(::port)?.let { runCatching { adb.connect(LOCAL, it) }.getOrDefault(false) } == true).takeIf { it }
        }
        if (connected == null) { paired = false; tell(SetupStep.Wrong); return }
        COMMANDS.forEach(::run)
        if (!Keeper(this).canRestart()) { tell(SetupStep.Refused); return }
        runCatching { adb.disconnect() }
        // It was only on for this
        runCatching { Settings.Global.putInt(contentResolver, DebugReminder.KEY, 0) }
        tell(SetupStep.Done)
        main.post {
            // Stays after the service ends: it is the way back to the app
            stopForeground(STOP_FOREGROUND_DETACH)
            stop()
        }
    }

    /** Waits for the command to finish: the stream closes. */
    private fun run(command: String) {
        runCatching {
            adb.openStream("shell:$command").use { stream ->
                val reader = thread { runCatching { stream.openInputStream().use { it.readBytes() } } }
                reader.join(8_000)
            }
        }
    }

    private fun tell(new: SetupStep) { main.post { show(new) } }

    private fun show(new: SetupStep) {
        step = new
        debugging = reminder.on()
        notices.notify(NOTICE, notice())
    }

    private fun notice(): Notification {
        val texts = localized()
        // Pops up only when it is time to type: before that, it would cover the switch the person has to tap
        val typing = step == SetupStep.Code
        val loud = typing || step == SetupStep.Done || step == SetupStep.Wrong
        val name = texts.getString(R.string.restart)
        val channel = if (loud) NotificationChannel(CODE, texts.getString(R.string.setup_type), NotificationManager.IMPORTANCE_HIGH)
            else NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_LOW)
        notices.createNotificationChannel(channel)
        val names = SetupState.read(this)
        val text = when (step) {
            SetupStep.Idle, SetupStep.Waiting -> if (debugging) texts.getString(R.string.pair_text, names.wirelessName, names.codeName)
                else texts.getString(R.string.wireless_title, names.wirelessName)
            SetupStep.Code -> texts.getString(R.string.setup_code)
            SetupStep.Working -> texts.getString(R.string.setup_working)
            SetupStep.Wrong -> texts.getString(R.string.setup_wrong, names.codeName)
            SetupStep.Refused -> texts.getString(R.string.setup_refused, names.securityOption ?: names.developerName)
            SetupStep.Done -> texts.getString(R.string.setup_done)
        }
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val builder = Notification.Builder(this, channel.id).setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle(if (typing) texts.getString(R.string.setup_type) else name).setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text)).setAutoCancel(step == SetupStep.Done)
            // Opening the app would close the screen that shows the code
            .setContentIntent(open.takeIf { !typing })
        if (typing) {
            val reply = PendingIntent.getForegroundService(this, 1, Intent(this, PhoneSetup::class.java).setAction(CODE),
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            builder.addAction(Notification.Action.Builder(Icon.createWithResource(this, R.drawable.ic_restart), texts.getString(R.string.setup_type), reply)
                .addRemoteInput(RemoteInput.Builder(CODE).setLabel(texts.getString(R.string.setup_digits)).build()).build())
        }
        return builder.build()
    }

    private fun stop() {
        if (step != SetupStep.Done) step = SetupStep.Idle
        if (reminder.on()) reminder.left() else reminder.finished()
        stopSelf()
    }

    override fun onDestroy() {
        running = false
        main.removeCallbacksAndMessages(null)
        searches.forEach { runCatching { nsd.stopServiceDiscovery(it) } }
        // An answer that arrives late must not bring the notification back
        searches.clear()
        work.execute { runCatching { adb.close() } }
        work.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val START = "start"
        private const val RETRY = "retry"
        private const val CODE = "code"
        private const val CHANNEL = "setup"
        private const val NOTICE = 5
        private const val LOCAL = "127.0.0.1"
        private val COMMANDS = listOf(
            "pm grant com.screenless android.permission.WRITE_SECURE_SETTINGS",
            // Tells when a bank closes
            "appops set com.screenless GET_USAGE_STATS allow"
        )

        var step by mutableStateOf(SetupStep.Idle)
            private set

        /** While it runs, it takes care of reminding about wireless debugging. */
        @Volatile var running = false
            private set

        fun start(context: Context) = send(context, START)
        fun retry(context: Context) = send(context, RETRY)
        private fun send(context: Context, action: String) {
            context.startForegroundService(Intent(context, PhoneSetup::class.java).setAction(action))
        }
    }
}
