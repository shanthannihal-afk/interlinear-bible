package org.openinterlinear.bible.data

import android.content.Context
import androidx.annotation.StringRes
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import org.openinterlinear.bible.R

/** Which Greek New Testament text to show; [mask] matches word.editions. */
enum class NtText(val mask: Int, @StringRes val label: Int) {
    CRITICAL(Edition.NA28.bit, R.string.nt_critical),
    TRADITIONAL(Edition.TR.bit, R.string.nt_traditional),
    BYZANTINE(Edition.BYZ.bit, R.string.nt_byzantine),
}

enum class ThemeMode(@StringRes val label: Int) {
    SYSTEM(R.string.theme_system), LIGHT(R.string.theme_light), DARK(R.string.theme_dark),
}

enum class FontChoice(@StringRes val label: Int) { SANS(R.string.font_sans), SERIF(R.string.font_serif) }

/** Space between interlinear words and lines. */
enum class Spacing(@StringRes val label: Int, val factor: Float) {
    COMPACT(R.string.spacing_compact, 0.7f),
    NORMAL(R.string.spacing_normal, 1f),
    RELAXED(R.string.spacing_relaxed, 1.6f),
}

/** Verse text and word meanings default to the phone's language when there's a pack for it. */
private fun defaultVerseLang() = Locale.getDefault().language.takeIf { it in setOf("te", "hi", "ta", "es") } ?: "en"
private fun defaultGlossLang() = if (Locale.getDefault().language == "es") "es" else "en"

data class Settings(
    /** Language of the full verse text: "en" (BSB) or a pack language. */
    val verseLang: String = "en",
    /** Language of the word glosses: "en" or a pack language with glosses. */
    val glossLang: String = "en",
    /** Language of the dictionary meanings in the word sheet; null follows the app language. */
    val meaningLang: String? = null,
    val ntText: NtText = NtText.CRITICAL,
    val showVerseText: Boolean = true,
    val showTranslit: Boolean = true,
    val showStrongs: Boolean = false,
    val showMorph: Boolean = false,
    val showCantillation: Boolean = false,
    // Appearance
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Android 12+ colours taken from the wallpaper. */
    val dynamicColor: Boolean = true,
    val highContrast: Boolean = false,
    // Reading & accessibility
    val textScale: Float = 1f,
    val boldText: Boolean = false,
    val readingFont: FontChoice = FontChoice.SANS,
    val originalFont: FontChoice = FontChoice.SERIF,
    val spacing: Spacing = Spacing.NORMAL,
    /** Text-to-speech rate; slower than normal by default, for learners. */
    val speechRate: Float = 0.75f,
) {
    /** The settings that change which data a chapter loads (the rest are display-only). */
    data class DataKey(val verseLang: String, val glossLang: String, val ntText: NtText)

    val dataKey get() = DataKey(verseLang, glossLang, ntText)
}

data class Position(val book: Int, val chapter: Int)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<Settings> = _state.asStateFlow()

    // Kept apart from Settings so saving the reading position doesn't reload the chapter.
    private val _lastPosition = MutableStateFlow(loadPosition())
    val lastPosition: StateFlow<Position?> = _lastPosition.asStateFlow()

    fun update(transform: (Settings) -> Settings) {
        val s = _state.updateAndGet(transform)
        prefs.edit()
            .putString("verseLang", s.verseLang)
            .putString("glossLang", s.glossLang)
            .putString("meaningLang", s.meaningLang)
            .putString("ntText", s.ntText.name)
            .putBoolean("showVerseText", s.showVerseText)
            .putBoolean("showTranslit", s.showTranslit)
            .putBoolean("showStrongs", s.showStrongs)
            .putBoolean("showMorph", s.showMorph)
            .putBoolean("showCantillation", s.showCantillation)
            .putString("themeMode", s.themeMode.name)
            .putBoolean("dynamicColor", s.dynamicColor)
            .putBoolean("highContrast", s.highContrast)
            .putFloat("textScale", s.textScale)
            .putBoolean("boldText", s.boldText)
            .putString("readingFont", s.readingFont.name)
            .putString("originalFont", s.originalFont.name)
            .putString("spacing", s.spacing.name)
            .putFloat("speechRate", s.speechRate)
            .apply()
    }

    fun saveLastPosition(book: Int, chapter: Int) {
        _lastPosition.value = Position(book, chapter)
        prefs.edit().putInt("lastBook", book).putInt("lastChapter", chapter).apply()
    }

    private inline fun <reified E : Enum<E>> enumPref(key: String, default: E): E =
        prefs.getString(key, null)?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default

    private fun load(): Settings {
        val d = Settings(verseLang = defaultVerseLang(), glossLang = defaultGlossLang())
        return Settings(
            verseLang = prefs.getString("verseLang", d.verseLang) ?: d.verseLang,
            glossLang = prefs.getString("glossLang", d.glossLang) ?: d.glossLang,
            meaningLang = prefs.getString("meaningLang", null),
            ntText = enumPref("ntText", d.ntText),
            showVerseText = prefs.getBoolean("showVerseText", d.showVerseText),
            showTranslit = prefs.getBoolean("showTranslit", d.showTranslit),
            showStrongs = prefs.getBoolean("showStrongs", d.showStrongs),
            showMorph = prefs.getBoolean("showMorph", d.showMorph),
            showCantillation = prefs.getBoolean("showCantillation", d.showCantillation),
            themeMode = enumPref("themeMode", d.themeMode),
            dynamicColor = prefs.getBoolean("dynamicColor", d.dynamicColor),
            highContrast = prefs.getBoolean("highContrast", d.highContrast),
            textScale = prefs.getFloat("textScale", d.textScale),
            boldText = prefs.getBoolean("boldText", d.boldText),
            readingFont = enumPref("readingFont", d.readingFont),
            originalFont = enumPref("originalFont", d.originalFont),
            spacing = enumPref("spacing", d.spacing),
            speechRate = prefs.getFloat("speechRate", d.speechRate),
        )
    }

    private fun loadPosition(): Position? {
        val book = prefs.getInt("lastBook", 0)
        return if (book == 0) null else Position(book, prefs.getInt("lastChapter", 1))
    }
}
