package com.screenless

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.security.cert.X509Certificate

class PhoneSetupTest {
    @Test fun acceptsTheCodeHoweverItIsTyped() {
        assertEquals("012345", pairingCode("012345"))
        assertEquals("012345", pairingCode(" 012 345 "))
        assertEquals("012345", pairingCode("٠١٢٣٤٥"))
    }

    @Test fun refusesWhatIsNotACode() = listOf("", "12345", "1234567", "12a456").forEach { assertNull(it, pairingCode(it)) }

    @Test fun certificateCarriesTheKeyAndIsSignedByIt() {
        val now = 1_800_000_000_000
        val keys = SetupKey.pair()
        val certificate = SetupKey.certificate(keys, now) as X509Certificate
        certificate.verify(keys.public)
        certificate.checkValidity(java.util.Date(now))
        assertEquals(keys.public, certificate.publicKey)
    }
}
