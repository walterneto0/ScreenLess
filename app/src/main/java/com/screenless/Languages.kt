package com.screenless

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/** The languages the app speaks, each by its own name. Every one except English has a `values-<code>` folder. */
val LANGUAGES = listOf(
    "in" to "Bahasa Indonesia", "de" to "Deutsch", "en" to "English", "es" to "Español", "fr" to "Français",
    "it" to "Italiano", "pt" to "Português", "tr" to "Türkçe", "ru" to "Русский", "ar" to "العربية",
    "hi" to "हिन्दी", "bn" to "বাংলা", "zh" to "简体中文", "ja" to "日本語", "ko" to "한국어"
)

/** Language chosen for the app. From Android 13 on the system keeps it; before that, the app does. */
class Languages(private val context: Context) {
    private val prefs = context.getSharedPreferences("language", Context.MODE_PRIVATE)

    private fun saved(): LocaleList = LocaleList.forLanguageTags(prefs.getString(KEY, null).orEmpty())

    private fun chosen() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        context.getSystemService(LocaleManager::class.java).applicationLocales else saved()

    /** Code from LANGUAGES, or null when following the phone. */
    fun current(): String? {
        val locale = chosen().takeIf { !it.isEmpty }?.get(0) ?: return null
        // Comparing locales covers old and new codes: Indonesian is both "in" and "id"
        return LANGUAGES.firstOrNull { Locale.forLanguageTag(it.first).language == locale.language }?.first
    }

    fun choose(activity: Activity, code: String?) {
        val list = LocaleList.forLanguageTags(code.orEmpty())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java).applicationLocales = list
        } else {
            prefs.edit().putString(KEY, code).commit()
            activity.recreate()
        }
    }

    /** After an upgrade to Android 13, hands the choice to the system once. */
    fun migrate() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !prefs.contains(KEY)) return
        if (chosen().isEmpty) context.getSystemService(LocaleManager::class.java).applicationLocales = saved()
        prefs.edit().clear().apply()
    }

    fun localized(): Context =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU || saved().isEmpty) context else context.inLocales(saved())

    /** The phone's own languages, whatever the app uses. */
    fun phone(): LocaleList = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        context.getSystemService(LocaleManager::class.java).systemLocales
    else Resources.getSystem().configuration.locales

    private companion object { const val KEY = "code" }
}

fun Context.inLocales(locales: LocaleList): Context = createConfigurationContext(Configuration().apply {
    fontScale = 0f // Undefined: keeps the phone's
    setLocales(locales)
})

/** Context whose texts are in the language chosen for the app. */
fun Context.localized() = Languages(this).localized()
