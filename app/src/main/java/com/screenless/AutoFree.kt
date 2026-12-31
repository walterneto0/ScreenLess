package com.screenless

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings

/** Apps de funcionalidade, liberados sozinhos no bloqueio geral. */
class AutoFree(context: Context) {
    private val pm = context.packageManager
    private val cache = HashMap<String, Boolean>()

    private val defaults by lazy {
        fun main(category: String) = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category)
        listOf(
            Intent(Settings.ACTION_SETTINGS), Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
            main(Intent.CATEGORY_APP_CALCULATOR), main(Intent.CATEGORY_APP_CONTACTS),
            main(Intent.CATEGORY_APP_MESSAGING), main(Intent.CATEGORY_APP_CALENDAR),
            main(Intent.CATEGORY_APP_MAPS), Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        ).mapNotNull { pm.resolveActivity(it, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName }.toSet()
    }

    fun contains(pkg: String) = cache.getOrPut(pkg) { check(pkg) }

    private fun check(pkg: String): Boolean {
        val info = try { pm.getApplicationInfo(pkg, 0) } catch (e: PackageManager.NameNotFoundException) { return false }
        // Jogos, vídeo e redes sociais nunca são liberados sozinhos
        if (info.category == ApplicationInfo.CATEGORY_GAME || info.category == ApplicationInfo.CATEGORY_VIDEO ||
            info.category == ApplicationInfo.CATEGORY_SOCIAL) return false
        val system = info.flags and ApplicationInfo.FLAG_SYSTEM != 0
        return pkg in defaults || pkg in BANKS ||
            info.category == ApplicationInfo.CATEGORY_MAPS ||
            info.category == ApplicationInfo.CATEGORY_PRODUCTIVITY ||
            freeByName(pkg, info.loadLabel(pm).toString(), system)
    }

    companion object {
        private val TOOLS = listOf("settings", "calculator", "calculadora", "camera", "câmera")
        private val WORDS = setOf("banco", "authenticator", "autenticador")

        /** Ferramentas só se vieram com o aparelho; bancos e autenticadores, pela palavra no nome visível. */
        fun freeByName(pkg: String, label: String, system: Boolean): Boolean {
            val text = "$pkg $label".lowercase()
            if (system && TOOLS.any { it in text }) return true
            return label.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).any { it in WORDS || it.endsWith("bank") }
        }

        private val BANKS = setOf("com.nu.production", "com.itau", "br.com.bb.android", "br.gov.caixa.tem",
            "br.com.gabba.Caixa", "com.bradesco", "com.santander.app", "br.com.intermedium",
            "com.c6bank.app", "com.picpay", "com.mercadopago.wallet", "br.gov.meugovbr")
    }
}
