package org.openinterlinear.bible.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet

/** Which Greek New Testament text to show; [mask] matches word.editions. */
enum class NtText(val mask: Int, val label: String) {
    CRITICAL(Edition.NA28.bit, "Critical (NA28)"),
    TRADITIONAL(Edition.TR.bit, "Textus Receptus (KJV)"),
    BYZANTINE(Edition.BYZ.bit, "Byzantine"),
}

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

enum class FontChoice(val label: String) { SANS("Sans-serif"), SERIF("Serif") }

/** Space between interlinear words and lines. */
enum class Spacing(val label: String, val factor: Float) {
    COMPACT("Compact", 0.7f),
    NORMAL("Normal", 1f),
    RELAXED("Relaxed", 1.6f),
}

data class Settings(
    /** Language of the full verse text: "en" (BSB) or a pack language. */
    val verseLang: String = "en",
    /** Language of the word glosses: "en" or a pack language with glosses. */
    val glossLang: String = "en",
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
        val d = Settings()
        return Settings(
            verseLang = prefs.getString("verseLang", d.verseLang) ?: d.verseLang,
            glossLang = prefs.getString("glossLang", d.glossLang) ?: d.glossLang,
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
