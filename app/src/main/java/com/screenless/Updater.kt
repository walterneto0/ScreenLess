package com.screenless

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.IOException
import java.security.MessageDigest
import kotlin.concurrent.thread

sealed interface UpdateStep {
    data object Idle : UpdateStep
    /** Android still has to be told that this app may install updates. */
    data object NeedsPermission : UpdateStep
    /** done: 0 to 1. */
    data class Downloading(val done: Float) : UpdateStep
    data object Installing : UpdateStep
    data object Failed : UpdateStep
}

/** Downloads the latest release and installs it over this version. Android refuses an APK signed with another key. */
object Updater {
    var step by mutableStateOf<UpdateStep>(UpdateStep.Idle)
        private set
    private val busy get() = step is UpdateStep.Downloading || step == UpdateStep.Installing

    fun start(context: Context) {
        if (busy) return
        val app = context.applicationContext
        if (!app.packageManager.canRequestPackageInstalls()) {
            step = UpdateStep.NeedsPermission
            return
        }
        step = UpdateStep.Downloading(0f)
        thread {
            try {
                install(app, Updates(app).release()?.apk ?: throw IOException("no APK"))
            } catch (e: Exception) {
                step = UpdateStep.Failed
            }
        }
    }

    /** Back from Settings: goes on by itself if it was allowed. */
    fun resume(context: Context) {
        if (step == UpdateStep.NeedsPermission && context.packageManager.canRequestPackageInstalls()) start(context)
    }

    fun close() { if (!busy) step = UpdateStep.Idle }

    fun failed() { step = UpdateStep.Failed }

    private fun install(context: Context, apk: Apk) {
        val installer = context.packageManager.packageInstaller
        // What an interrupted download left behind
        installer.mySessions.forEach { runCatching { installer.abandonSession(it.sessionId) } }
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(context.packageName)
        params.setSize(apk.size)
        if (Build.VERSION.SDK_INT >= 31) params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        val id = installer.createSession(params)
        try {
            installer.openSession(id).use { session ->
                session.openWrite("apk", 0, apk.size).use { out ->
                    download(apk) { bytes, count -> out.write(bytes, 0, count) }
                    session.fsync(out)
                }
                val result = PendingIntent.getBroadcast(context, id,
                    Intent(context, UpdateReceiver::class.java).setAction(UpdateReceiver.RESULT),
                    PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                // Before asking for it: the result can come at once
                step = UpdateStep.Installing
                session.commit(result.intentSender)
            }
        } catch (e: Exception) {
            runCatching { installer.abandonSession(id) }
            throw e
        }
    }

    private fun download(apk: Apk, write: (ByteArray, Int) -> Unit) {
        val connection = Updates.connect(apk.url)
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(64 * 1024)
            var total = 0L
            connection.inputStream.use { input ->
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                    write(buffer, count)
                    total += count
                    step = UpdateStep.Downloading((total.toFloat() / apk.size).coerceAtMost(1f))
                }
            }
            val sum = digest.digest().joinToString("") { "%02x".format(it) }
            if (total != apk.size || apk.sha256 != null && apk.sha256 != sum) throw IOException("damaged download")
        } finally {
            connection.disconnect()
        }
    }
}

/** Result of the installation and, already in the new version, the notice that it changed. */
class UpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) Keeper(context).updated()
        if (intent.action != RESULT) return
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_SUCCESS -> Unit
            // Android wants to confirm with the user
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION") // The typed version only exists from Android 13
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                try {
                    context.startActivity(confirm!!.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: Exception) {
                    Updater.failed()
                }
            }
            else -> Updater.failed()
        }
    }

    companion object { const val RESULT = "com.screenless.UPDATE_RESULT" }
}
