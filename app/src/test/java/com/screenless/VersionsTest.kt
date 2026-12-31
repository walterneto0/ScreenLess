package com.screenless

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionsTest {
    @Test fun comparesNumberByNumber() {
        assertTrue(Versions.newer("v0.2", "0.1"))
        assertTrue(Versions.newer("0.10", "0.9"))
        assertTrue(Versions.newer("0.1.1", "0.1"))
        assertTrue(Versions.newer("1.0", "0.9.9"))
    }

    @Test fun sameOrOlderIsNotNewer() {
        assertFalse(Versions.newer("v0.1", "0.1"))
        assertFalse(Versions.newer("0.1.0", "0.1"))
        assertFalse(Versions.newer("0.1", "0.2"))
    }

    @Test fun unreadableIsNeverNewer() {
        assertFalse(Versions.newer("latest", "0.1"))
        assertFalse(Versions.newer("", "0.1"))
        assertFalse(Versions.newer("9.0", ""))
    }
}
