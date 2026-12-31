package com.screenless

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    private val start = Now(wall = 1_000_000, elapsed = 5_000, boot = 1)
    private val block = Rules.newBlock("app", start)
    private fun after(ms: Long) = Now(start.wall + ms, start.elapsed + ms, 1)

    @Test fun bloqueiaAteOFim() = assertTrue(Rules.isBlocked("app", block, null, after(Rules.DAY - 1), "tel"))
    @Test fun liberaNoFim() = assertFalse(Rules.isBlocked("app", block, null, after(Rules.DAY), "tel"))
    @Test fun nuncaBloqueiaTelefone() = assertFalse(Rules.isBlocked("app", block, null, start, "app"))
    @Test fun semBloqueioLibera() = assertFalse(Rules.isBlocked("app", null, null, start, "tel"))
    @Test fun mudarAHoraNaoLibera() =
        assertTrue(Rules.isBlocked("app", block, null, start.copy(wall = start.wall + 2 * Rules.DAY), "tel"))
    @Test fun aposReiniciarUsaAHora() =
        assertEquals(Rules.DAY - 1000, Rules.remaining(block, Now(start.wall + 1000, 10, 2)))
    @Test fun protegeAdministrador() = assertTrue(Rules.isAdminScreen("x.DeviceAdminAdd", true, true))

    @Test fun liberaPorCincoMinutos() {
        val unlock = Rules.newUnlock("app", start)
        assertFalse(Rules.isBlocked("app", block, unlock, after(Rules.UNLOCK_TIME - 1), "tel"))
        assertTrue(Rules.isBlocked("app", block, unlock, after(Rules.UNLOCK_TIME), "tel"))
    }
    @Test fun limiteDeDoisAteAs6h() {
        val window = Rules.newQuotaWindow(start, java.util.TimeZone.getTimeZone("UTC"))
        assertEquals(6 * 60 * 60 * 1000L, window.endWall)
        assertEquals(0, Rules.unlocksLeft(2, window, start))
        assertEquals(2, Rules.unlocksLeft(2, window, after(6 * 60 * 60 * 1000L)))
    }
}
