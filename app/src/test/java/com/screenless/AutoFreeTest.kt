package com.screenless

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoFreeTest {
    @Test fun ferramentaSoDoSistema() {
        assertTrue(AutoFree.freeByName("com.sec.android.app.camera", "Câmera", true))
        assertFalse(AutoFree.freeByName("com.x.camera", "Beauty Camera", false))
    }
    @Test fun bancoPelaPalavraNoNome() {
        assertTrue(AutoFree.freeByName("x.y", "PagBank", false))
        assertTrue(AutoFree.freeByName("x.y", "Banco Inter: conta", false))
        assertFalse(AutoFree.freeByName("com.bank.fun", "Bankrupt", false))
    }
}
