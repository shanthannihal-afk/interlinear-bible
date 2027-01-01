package org.openinterlinear.bible

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * The app's display language. Android 13+ has per-app languages built in (also
 * reachable from system settings); on older versions the choice is stored here
 * and applied to each activity's context.
 */
object AppLanguage {
    /** Languages the UI is translated into; "" means "follow the phone". */
    val supported = listOf("en", "te", "hi", "ta", "es") + OwnTexts.languages

    private const val PREFS = "app_language"
    private const val KEY = "tag"

    fun current(context: Context): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java).applicationLocales.let {
                if (it.isEmpty) "" else it[0].language
            }
        } else {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: ""
        }

    fun set(activity: Activity, tag: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // The system recreates the activity with the new configuration.
            activity.getSystemService(LocaleManager::class.java).applicationLocales =
                if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        } else {
            activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, tag).commit()
            if (tag.isEmpty()) Locale.setDefault(Resources.systemLocale)
            activity.recreate()
        }
    }

    /** [lang] if the app is translated into it, else English, which the app falls back to. */
    fun orEnglish(lang: String): String = lang.takeIf { it in supported } ?: "en"

    /** The language the app is shown in when [tag] is chosen; "" is the phone's own language. */
    fun shown(context: Context, tag: String): String = orEnglish(
        when {
            tag.isNotEmpty() -> tag
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                context.getSystemService(LocaleManager::class.java).systemLocales[0].language
            else -> Resources.systemLocale.language
        },
    )

    /** [base] with the app's texts in the chosen language: for activities, and for what the app shows outside them. */
    fun wrap(base: Context): Context = OwnTexts.wrap(stored(base))

    /** Applies the stored language to a base context (Android 12 and older). */
    private fun stored(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val tag = base.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "")
        if (tag.isNullOrEmpty()) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration).apply { setLocale(locale) }
        return base.createConfigurationContext(config)
    }

    /** A language's [own] name, empty where nobody gives it, and its [english] name. */
    data class Name(val own: String, val english: String)

    /** The languages that only Bibles are in, from the list of downloads: Android does not know the names of most of them. */
    @Volatile var ofBibles: Map<String, Name> = emptyMap()

    /** A language's name in that language, e.g. "తెలుగు", "Español". */
    fun nativeName(tag: String): String {
        ofBibles[tag]?.let { return it.own.ifEmpty { it.english } }
        val locale = Locale.forLanguageTag(tag)
        return locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
    }

    /** A language's name in the app's language [ui]: "Gujarati", "గుజరాతీ"; in English where Android has no other. */
    fun nameIn(tag: String, ui: String): String {
        val english = ofBibles[tag]?.english
        if (english != null && (ui == "en" || tag.length > 2)) return english
        val locale = Locale.forLanguageTag(ui)
        val name = Locale.forLanguageTag(tag).getDisplayLanguage(locale)
        return if (name == tag) english ?: name else name.replaceFirstChar { it.titlecase(locale) }
    }

    private object Resources {
        val systemLocale: Locale get() = android.content.res.Resources.getSystem().configuration.locales[0]
    }
}
