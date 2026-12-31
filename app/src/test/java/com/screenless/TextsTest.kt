package com.screenless

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextsTest {
    @Test fun searchIgnoresAccentsCaseAndSpaces() {
        assertTrue(matches("video", "Vídeos curtos"))
        assertTrue(matches("VÍDEO ", "videos"))
        assertTrue(matches("", "Agenda"))
        assertFalse(matches("insta", "YouTube"))
    }

    @Test fun formatsDuration() {
        assertEquals("45 min", duration(45))
        assertEquals("2 h", duration(120))
        assertEquals("3 h 20 min", duration(200))
        assertEquals(1, minutesLeft(1))
        assertEquals(1440, minutesLeft(Rules.DAY))
    }
}
