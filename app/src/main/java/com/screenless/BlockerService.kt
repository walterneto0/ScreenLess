package com.screenless

import android.accessibilityservice.AccessibilityService
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.telecom.TelecomManager
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

class BlockerService : AccessibilityService() {
    private var screenPackage = ""
    private var screenClass = ""

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val pkg = event.packageName?.toString() ?: return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            screenPackage = pkg
            screenClass = event.className?.toString() ?: ""
            Log.d("ScreenLess", "tela: $pkg $screenClass") // só nomes, nunca conteúdo
            val store = BlockStore(this)
            val dialer = getSystemService(TelecomManager::class.java)?.defaultDialerPackage
            if (Rules.isBlocked(pkg, store.get(pkg), store.now(), dialer)) {
                block("App bloqueado pelo ScreenLess")
                return
            }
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
