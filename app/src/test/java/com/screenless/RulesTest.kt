package com.screenless

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    private val start = Now(wall = 1_000_000, elapsed = 5_000, boot = 1)
    private val block = Rules.newBlock("app", start)
    private fun after(ms: Long) = Now(start.wall + ms, start.elapsed + ms, 1)

    @Test fun bloqueiaAteOFim() = assertTrue(Rules.isBlocked("app", block, after(Rules.DAY - 1), "tel"))
    @Test fun liberaNoFim() = assertFalse(Rules.isBlocked("app", block, after(Rules.DAY), "tel"))
    @Test fun nuncaBloqueiaTelefone() = assertFalse(Rules.isBlocked("app", block, start, "app"))
    @Test fun semBloqueioLibera() = assertFalse(Rules.isBlocked("app", null, start, "tel"))
    @Test fun mudarAHoraNaoLibera() =
        assertTrue(Rules.isBlocked("app", block, start.copy(wall = start.wall + 2 * Rules.DAY), "tel"))
    @Test fun aposReiniciarUsaAHora() =
        assertEquals(Rules.DAY - 1000, Rules.remaining(block, Now(start.wall + 1000, 10, 2)))
    @Test fun protegeAdministrador() = assertTrue(Rules.isAdminScreen("x.DeviceAdminAdd", true, true))
}
