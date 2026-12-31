package com.screenless

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextsTest {
    @Test fun buscaIgnoraAcentoMaiusculaEEspacos() {
        assertTrue(matches("video", "Vídeos curtos"))
        assertTrue(matches("VÍDEO ", "videos"))
        assertTrue(matches("", "Agenda"))
        assertFalse(matches("insta", "YouTube"))
    }

    @Test fun duracao() {
        assertEquals("45 min", duration(45))
        assertEquals("2 h", duration(120))
        assertEquals("3 h 20 min", duration(200))
        assertEquals(1, minutesLeft(1))
        assertEquals(1440, minutesLeft(Rules.DAY))
    }

    @Test fun desbloqueios() {
        assertEquals("Sem desbloqueios hoje", unlocksText(0))
        assertEquals("1 desbloqueio restante hoje", unlocksText(1))
        assertEquals("2 desbloqueios restantes hoje", unlocksText(2))
    }
}
