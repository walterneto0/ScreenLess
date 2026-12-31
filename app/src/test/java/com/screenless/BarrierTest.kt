package com.screenless

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BarrierTest {
    private val settings = "com.android.settings"
    private val miui = "com.miui.securitycenter"
    private val installer = "com.google.android.packageinstaller"

    private fun guarded(pkg: String, cls: String, vararg texts: String, admin: Boolean = true) =
        Barrier.guarded(pkg, cls, admin, "Bloqueia o app escolhido.") { t -> texts.any { it.contains(t, ignoreCase = true) } }

    @Test fun closesScreensThatDisable() {
        assertTrue(guarded(settings, "x.DeviceAdminAdd", "ScreenLess"))
        assertTrue(guarded(settings, "x.SubSettings", "Bloqueia o app escolhido."))
        assertTrue(guarded(settings, "x.SubSettings", "ScreenLess", "Forçar parada"))
        assertTrue(guarded(miui, "com.miui.appmanager.ApplicationsDetailsActivity", "ScreenLess"))
        assertTrue(guarded(installer, "com.android.packageinstaller.UninstallerActivity", "ScreenLess"))
        assertTrue(guarded(installer, "android.app.AlertDialog", "ScreenLess", "Você quer desinstalar este app?"))
    }

    @Test fun leavesTheRest() {
        assertFalse(guarded(settings, "x.SubSettings", "ScreenLess"))
        assertFalse(guarded(settings, "x.DeviceAdminAdd", "ScreenLess", admin = false))
        assertFalse(guarded(miui, "x.PermissionsEditorActivity", "ScreenLess", "Outras permissões"))
        assertFalse(guarded(miui, "com.miui.appmanager.ApplicationsDetailsActivity", "YouTube", "Forçar parada"))
        assertFalse(guarded(installer, "x.InstallActivity", "ScreenLess", "Atualizar"))
        assertFalse(guarded("com.other", "x", "ScreenLess", "Forçar parada"))
    }

    @Test fun requestWaitsOpensAndExpires() {
        val start = Now(1_000_000, 5_000, 1)
        val request = Rules.newBlock("uninstall", start)
        fun at(ms: Long) = Rules.exitPhase(request, Now(start.wall + ms, start.elapsed + ms, 1))
        assertEquals(ExitPhase.None, Rules.exitPhase(null, start))
        assertEquals(ExitPhase.Waiting(1), at(Rules.DAY - 1))
        assertEquals(ExitPhase.Open(Rules.EXIT_WINDOW), at(Rules.DAY))
        assertEquals(ExitPhase.Open(1), at(Rules.DAY + Rules.EXIT_WINDOW - 1))
        assertEquals(ExitPhase.None, at(Rules.DAY + Rules.EXIT_WINDOW))
        assertEquals(ExitPhase.Waiting(Rules.DAY), Rules.exitPhase(request, start.copy(wall = start.wall + 2 * Rules.DAY)))
    }

    @Test fun restartKeepsOtherServices() {
        val me = "com.screenless/com.screenless.BlockerService"
        assertEquals("a/b:$me", ServiceList.with("a/b", "com.screenless", me))
        assertEquals("a/b:$me", ServiceList.with("com.screenless/.BlockerService:a/b", "com.screenless", me))
        assertEquals(me, ServiceList.with(null, "com.screenless", me))
        assertEquals(listOf("a/b"), ServiceList.without("a/b:$me", "com.screenless"))
        assertFalse(ServiceList.contains("com.screenless2/x", "com.screenless"))
    }
}
