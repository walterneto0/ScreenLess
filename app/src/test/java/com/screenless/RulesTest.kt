package com.screenless

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    private val blocked = setOf(Rules.YOUTUBE)

    @Test fun bloqueiaYoutube() = assertTrue(Rules.isBlocked(Rules.YOUTUBE, blocked, "tel"))
    @Test fun liberaOutros() = assertFalse(Rules.isBlocked("outro", blocked, "tel"))
    @Test fun nuncaBloqueiaTelefone() = assertFalse(Rules.isBlocked("tel", setOf("tel"), "tel"))
    @Test fun protegeSoQuandoAtivo() {
        assertTrue(Rules.isAdminScreen("x.DeviceAdminAdd", true, true))
        assertFalse(Rules.isAdminScreen("x.DeviceAdminAdd", true, false))
        assertFalse(Rules.isAdminScreen("x.DeviceAdminAdd", false, true))
    }
}
