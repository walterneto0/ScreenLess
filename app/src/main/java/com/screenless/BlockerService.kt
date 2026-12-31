package com.screenless

import android.accessibilityservice.AccessibilityService
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

class BlockerService : AccessibilityService() {
    private var screenPackage = ""
    private var screenClass = ""

    private var shownAt = 0L
    private var guardedAt = 0L
    private var shortsAt = 0L
    private val shorts by lazy { ShortVideos(this) }
    private val exit by lazy { Exit(this) }
    private var tickAt = 0L
    private val policy by lazy { Policy(this) }
    private val handler = Handler(Looper.getMainLooper())

    // Pega o app que já está aberto quando os 5 minutos acabam
    private val tick = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            val spent = (now - tickAt).coerceAtMost(3_000)
            tickAt = now
            // Só trabalha com a tela ligada
            if (getSystemService(PowerManager::class.java).isInteractive) {
                rootInActiveWindow?.packageName?.toString()?.let {
                    if (it == screenPackage) guard(it)
                    leaveShorts(it)
                    if (!check(it) && policy.limits.current(it) != null) {
                        policy.limits.add(it, spent)
                    }
                }
            }
            handler.postDelayed(this, 2_000)
        }
    }

    override fun onServiceConnected() {
        running = true
        Keeper(this).connected()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacks(tick)
        super.onDestroy()
    }

    private fun check(pkg: String): Boolean {
        if (policy.reason(pkg) == null) return false
        if (SystemClock.elapsedRealtime() - shownAt < 1_500) return true
        shownAt = SystemClock.elapsedRealtime()
        startActivity(Intent(this, BlockActivity::class.java).putExtra("pkg", pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        // Se o fabricante impedir a tela de bloqueio, volta ao início
        handler.postDelayed({
            if (rootInActiveWindow?.packageName?.toString() == pkg) performGlobalAction(GLOBAL_ACTION_HOME)
        }, 1_200)
        return true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val pkg = event.packageName?.toString() ?: return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            screenPackage = pkg
            screenClass = event.className?.toString() ?: ""
            if (check(pkg)) return
        }
        if (pkg == screenPackage) guard(pkg)
        leaveShorts(pkg)
    }

    private fun showsShorts(video: ShortVideo): Boolean {
        val root = rootInActiveWindow?.takeIf { it.packageName?.toString() in video.pkgs } ?: return false
        // Instagram: sem reler, o player volta à tela ainda marcado como oculto.
        // YouTube: a releitura falha e mantém o valor já lido, que está certo. Por isso o retorno é ignorado.
        fun visible(id: String) = root.findAccessibilityNodeInfosByViewId(id).filter { it.refresh(); it.isVisibleToUser }
        return when (val target = video.target) {
            Target.WholeApp -> true
            is Target.Player -> visible(target.viewId).isNotEmpty()
            // Com foco, o texto é o que está sendo digitado, não a página aberta
            is Target.Address -> visible(target.viewId).any { !it.isFocused && ShortUrls.matches(it.text?.toString().orEmpty()) }
        }
    }

    /** Sai do player de vídeos curtos sem fechar o app. */
    private fun leaveShorts(pkg: String) {
        val video = ShortVideos.of(pkg) ?: return
        val now = SystemClock.elapsedRealtime()
        // Os vídeos geram muitos eventos: no máximo uma busca a cada 300 ms
        if (now < shortsAt || !shorts.blocked(video)) return
        shortsAt = now + 300
        if (!showsShorts(video)) return
        // Espera a tela anterior aparecer, para não voltar duas vezes
        shortsAt = now + 1_500
        Toast.makeText(this, "${video.name}: bloqueado", Toast.LENGTH_SHORT).show()
        if (video.target == Target.WholeApp) {
            performGlobalAction(GLOBAL_ACTION_HOME)
            return
        }
        performGlobalAction(GLOBAL_ACTION_BACK)
        handler.postDelayed({
            if (showsShorts(video)) {
                if (video.target is Target.Address) leavePage(video) else performGlobalAction(GLOBAL_ACTION_HOME)
            }
        }, 1_200)
    }

    /** A página anterior também era de vídeo curto: abre outra, para o navegador não ficar preso nela. */
    private fun leavePage(video: ShortVideo) {
        shortsAt = SystemClock.elapsedRealtime() + 3_000
        val page = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/"))
            .setPackage(rootInActiveWindow?.packageName?.toString() ?: video.key).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { startActivity(page) } catch (e: ActivityNotFoundException) { }
        handler.postDelayed({ if (showsShorts(video)) performGlobalAction(GLOBAL_ACTION_HOME) }, 2_500)
    }

    /** Fecha as telas que desligariam ou removeriam o ScreenLess. */
    private fun guard(pkg: String) {
        if (!Barrier.watches(pkg) || SystemClock.elapsedRealtime() - guardedAt < 500 || exit.released()) return
        val root = rootInActiveWindow?.takeIf { it.packageName?.toString() == pkg } ?: return
        val guarded = Barrier.guarded(pkg, screenClass, exit.adminActive(), getString(R.string.service_description)) {
            root.findAccessibilityNodeInfosByText(it).isNotEmpty()
        }
        if (guarded) {
            guardedAt = SystemClock.elapsedRealtime()
            block("Protegido. Para desinstalar, peça no ScreenLess.")
        }
    }

    private fun block(message: String) {
        performGlobalAction(GLOBAL_ACTION_HOME)
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onInterrupt() {}

    companion object {
        /** Ligado neste processo; some junto com ele se travar. */
        @Volatile var running = false
            private set
    }
}
