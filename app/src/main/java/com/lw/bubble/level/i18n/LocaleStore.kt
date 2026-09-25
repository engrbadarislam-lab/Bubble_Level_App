package com.lw.bubble.level.i18n

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * In-app language switching.
 *
 * Deliberately backed by SharedPreferences, not DataStore: the language has to
 * be readable *synchronously* inside Activity.attachBaseContext(), which runs
 * long before any coroutine could finish reading DataStore. This is the one
 * place a blocking read is the right call.
 */
object LocaleStore {
    private const val PREFS = "locale"
    private const val KEY_LANG = "lang"

    /** Languages offered in the picker. Add a values-xx/strings.xml for each. */
    val supported: List<Language> = listOf(
        Language("en", "English", "English", "🇺🇸"),
        Language("hi", "Hindi", "हिन्दी", "🇮🇳"),
        Language("es", "Spanish", "Español", "🇪🇸"),
        Language("pt", "Portuguese", "Português", "🇧🇷"),
        Language("fr", "French", "Français", "🇫🇷"),
        Language("de", "German", "Deutsch", "🇩🇪"),
        Language("ru", "Russian", "Русский", "🇷🇺"),
        Language("ar", "Arabic", "العربية", "🇸🇦"),
        Language("in", "Indonesian", "Indonesia", "🇮🇩"),   // Android's legacy tag for "id"
        Language("tr", "Turkish", "Türkçe", "🇹🇷"),
    )

    fun get(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LANG, null)
            ?: defaultLanguage()

    fun set(context: Context, tag: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_LANG, tag).apply()
    }

    fun displayName(tag: String): String =
        supported.firstOrNull { it.tag == tag }?.native ?: tag

    /** Flag emoji for [tag], e.g. to show beside the current language in the menu. */
    fun flag(tag: String): String =
        supported.firstOrNull { it.tag == tag }?.flag ?: "🌐"

    /** Falls back to English if the device language isn't one we ship. */
    private fun defaultLanguage(): String {
        val device = Locale.getDefault().language
        return if (supported.any { it.tag == device }) device else "en"
    }

    /** Wraps a context so resources resolve in [tag]. Call from attachBaseContext. */
    fun wrap(base: Context, tag: String = get(base)): Context {
        val locale = Locale(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)   // gives us RTL for Arabic for free
        return base.createConfigurationContext(config)
    }
}

data class Language(
    val tag: String,
    val english: String,
    val native: String,
    val flag: String,        // flag emoji shown in the picker
)