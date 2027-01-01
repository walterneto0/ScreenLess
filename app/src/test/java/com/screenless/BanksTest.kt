package com.screenless

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BanksTest {
    private val bank = "com.nu.production"

    @Test fun knowsBanksOnlyByTheirExactName() {
        assertTrue(Banks.contains(bank))
        // A university whose name looks like a bank's
        assertFalse(Banks.contains("com.uninter.app"))
        assertFalse(Banks.contains("com.nu.production.fake"))
    }

    @Test fun staysInTheBankWhileNothingElseOpens() = assertEquals(bank, Banks.front(bank, emptyList()))

    @Test fun permissionScreensDoNotLeaveTheBank() =
        assertEquals(bank, Banks.front(bank, listOf(bank, "com.google.android.permissioncontroller")))

    @Test fun openingAnotherAppLeavesIt() = assertEquals("com.home", Banks.front(bank, listOf(bank, "com.home")))

    @Test fun comingBackCounts() = assertEquals(bank, Banks.front(bank, listOf("com.home", bank)))
}
