package com.screenless

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BankHintTest {
    private val now = 1_000_000_000_000

    @Test fun leavingRightAwayLooksLikeTheBankClosed() {
        assertTrue(BankHint.closedByItself(5_000, 5_400))
        assertTrue(BankHint.closedByItself(5_000, 20_000))
    }

    @Test fun usingTheBankDoesNot() = assertFalse(BankHint.closedByItself(5_000, 20_001))

    @Test fun tellsTheFirstTimeAndOnceADay() {
        assertTrue(BankHint.mayTell(0, now))
        assertFalse(BankHint.mayTell(now, now + 60_000))
        assertTrue(BankHint.mayTell(now, now + Rules.DAY))
    }

    @Test fun aClockSetBackDoesNotSilenceIt() = assertTrue(BankHint.mayTell(now, now - 1))
}
