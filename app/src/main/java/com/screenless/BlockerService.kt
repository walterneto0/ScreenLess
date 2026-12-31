package com.screenless

import android.accessibilityservice.AccessibilityService
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.telecom.TelecomManager
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

class BlockerService : AccessibilityService() {
    private var screenPackage = ""
    private var screenClass = ""

    private var shownAt = 0L
    private val handler = Handler(Looper.getMainLooper())

    // Pega o app que já está aberto quando os 5 minutos acabam
    private val tick = object : Runnable {
        override fun run() {
            rootInActiveWindow?.packageName?.toString()?.let { check(it) }
            handler.postDelayed(this, 2_000)
        }
    }

    override fun onServiceConnected() {
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        super.onDestroy()
    }

    private fun check(pkg: String): Boolean {
        val store = BlockStore(this)
        val dialer = getSystemService(TelecomManager::class.java)?.defaultDialerPackage
        if (!Rules.isBlocked(pkg, store.get(pkg), store.unlockOf(pkg), store.now(), dialer)) return false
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
            Log.d("ScreenLess", "tela: $pkg $screenClass") // só nomes, nunca conteúdo
            if (check(pkg)) return
        }
        if (pkg != screenPackage) return
        val admin = getSystemService(DevicePolicyManager::class.java)
            .isAdminActive(ComponentName(this, AdminReceiver::class.java))
        val showsName = !rootInActiveWindow?.findAccessibilityNodeInfosByText("ScreenLess").isNullOrEmpty()
        if (Rules.isAdminScreen(screenClass, showsName, admin)) {
            screenClass = ""
            block("Desativação bloqueada")
        }
    }

    private fun block(message: String) {
        performGlobalAction(GLOBAL_ACTION_HOME)
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onInterrupt() {}
}
