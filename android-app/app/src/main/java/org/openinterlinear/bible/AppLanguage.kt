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
    val supported = listOf("en", "te", "hi", "ta", "es")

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

    /** Applies the stored language to an activity's base context (Android 12 and older). */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val tag = base.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "")
        if (tag.isNullOrEmpty()) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration).apply { setLocale(locale) }
        return base.createConfigurationContext(config)
    }

    /** A language's name in that language, e.g. "తెలుగు", "Español". */
    fun nativeName(tag: String): String {
        val locale = Locale.forLanguageTag(tag)
        return locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
    }

    private object Resources {
        val systemLocale: Locale get() = android.content.res.Resources.getSystem().configuration.locales[0]
    }
}
