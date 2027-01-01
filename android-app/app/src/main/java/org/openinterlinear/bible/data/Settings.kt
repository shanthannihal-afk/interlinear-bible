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
    /**
     * The complete Bible shown with the interlinear: "en" (BSB), a pack language ("te"
     * for the IRV, "es" for the Reina-Valera) or an extra Bible ("en-kjv", "te-otcv").
     */
    val verseText: String = "en",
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
    /** Android 12+ colours taken from the wallpaper instead of the app's own (Codex) colours. */
    val dynamicColor: Boolean = false,
    val highContrast: Boolean = false,
    /** On a journey, the card tells the story of each stop; otherwise it is one line, and the map has the room. */
    val journeyStory: Boolean = false,
    /** The maps lean back and show the hills standing up. */
    val mapHills: Boolean = true,
    // Reading & accessibility
    val textScale: Float = 1f,
    val boldText: Boolean = false,
    val readingFont: FontChoice = FontChoice.SANS,
    val originalFont: FontChoice = FontChoice.SERIF,
    val spacing: Spacing = Spacing.NORMAL,
    /** Text-to-speech rate; slower than normal by default, for learners. */
    val speechRate: Float = 0.75f,
) {
    /** Language of [verseText]. */
    val verseLang: String get() = verseText.substringBefore('-')

    /** The settings that change which data a chapter loads (the rest are display-only). */
    data class DataKey(val verseText: String, val glossLang: String, val ntText: NtText)

    val dataKey get() = DataKey(verseText, glossLang, ntText)

    /**
     * The settings after the app's language changes [from] one [to] another. A Bible or word
     * glosses in the old language follow to the new one, and back again; a reader who chose
     * another language for them keeps it. [texts] are the Bibles on the phone, [glosses] the
     * languages with word glosses, and [last] the Bible last read in the new language.
     */
    fun followLanguage(from: String, to: String, texts: Set<String>, glosses: Set<String>, last: String?) = copy(
        verseText = if (verseLang == from) last?.takeIf { it in texts } ?: to.takeIf { it in texts } ?: verseText else verseText,
        glossLang = if (glossLang == from || glossLang == "en") to.takeIf { it in glosses } ?: "en" else glossLang,
        meaningLang = null, // meanings follow the app's language again
    )

    /** The settings after the Bible [key] was removed from the phone: with [left], the first in its language, else the app's language [lang], else English. */
    fun withoutBible(key: String, left: List<VerseTextInfo>, lang: String) = if (verseText != key) this else copy(
        verseText = (left.firstOrNull { it.lang == verseLang && it.key != key } ?: left.firstOrNull { it.lang == lang && it.key != key })?.key ?: "en",
    )

    /** The settings after the language [lang] was removed from the phone. */
    fun without(lang: String) = copy(
        verseText = if (verseText == lang) "en" else verseText,
        glossLang = if (glossLang == lang) "en" else glossLang,
        meaningLang = meaningLang.takeIf { it != lang },
    )
}

data class Position(val book: Int, val chapter: Int)

/** Goes up when the terms of use change so much that everybody should see them again. */
private const val TERMS = 1

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<Settings> = _state.asStateFlow()

    // Kept apart from Settings so saving the reading position doesn't reload the chapter.
    private val _lastPosition = MutableStateFlow(loadPosition())
    val lastPosition: StateFlow<Position?> = _lastPosition.asStateFlow()

    private val _lastVerse = MutableStateFlow(prefs.getInt("lastVerse", 1))
    /** The verse at the top of the page in [lastPosition], to continue from. */
    val lastVerse: StateFlow<Int> = _lastVerse.asStateFlow()

    /** The Bible last read in [lang] ("en-kjv"), or null: switching languages and back returns to it. */
    fun lastTextIn(lang: String): String? = prefs.getString("lastText.$lang", null)

    fun update(transform: (Settings) -> Settings) {
        val before = _state.value
        val s = _state.updateAndGet(transform)
        prefs.edit()
            .putString("lastText.${before.verseLang}", before.verseText)
            .putString("lastText.${s.verseLang}", s.verseText)
            .putString("verseText", s.verseText)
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
            .putBoolean("journeyStory", s.journeyStory)
            .putBoolean("mapHills", s.mapHills)
            .putFloat("textScale", s.textScale)
            .putBoolean("boldText", s.boldText)
            .putString("readingFont", s.readingFont.name)
            .putString("originalFont", s.originalFont.name)
            .putString("spacing", s.spacing.name)
            .putFloat("speechRate", s.speechRate)
            .apply()
    }

    private val _tipsDismissed = MutableStateFlow(prefs.getBoolean("tipsDismissed", false))
    /** Whether the "how to study" tips on the Today screen were put away. */
    val tipsDismissed: StateFlow<Boolean> = _tipsDismissed.asStateFlow()

    fun setTipsDismissed(dismissed: Boolean) {
        _tipsDismissed.value = dismissed
        prefs.edit().putBoolean("tipsDismissed", dismissed).apply()
    }

    private val _termsSeen = MutableStateFlow(prefs.getInt("termsSeen", 0) >= TERMS)
    /** Whether the reader has seen the first page with the terms of use. */
    val termsSeen: StateFlow<Boolean> = _termsSeen.asStateFlow()

    fun setTermsSeen() {
        _termsSeen.value = true
        prefs.edit().putInt("termsSeen", TERMS).apply()
    }

    private val _recentSearches = MutableStateFlow(
        prefs.getString("recentSearches", null)?.split('\n')?.filter { it.isNotBlank() }.orEmpty(),
    )
    /** The last few searches, newest first. Stay on the phone like everything else. */
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    fun addRecentSearch(query: String) {
        val q = query.trim().replace('\n', ' ')
        if (q.isEmpty()) return
        val list = (listOf(q) + _recentSearches.value.filterNot { it.equals(q, ignoreCase = true) }).take(8)
        _recentSearches.value = list
        prefs.edit().putString("recentSearches", list.joinToString("\n")).apply()
    }

    fun clearRecentSearches() {
        _recentSearches.value = emptyList()
        prefs.edit().remove("recentSearches").apply()
    }

    fun saveLastPosition(book: Int, chapter: Int, verse: Int = 1) {
        _lastVerse.value = verse
        _lastPosition.value = Position(book, chapter)
        prefs.edit().putInt("lastBook", book).putInt("lastChapter", chapter).putInt("lastVerse", verse).apply()
    }

    private inline fun <reified E : Enum<E>> enumPref(key: String, default: E): E =
        prefs.getString(key, null)?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default

    private fun load(): Settings {
        // Version 1.1 brought the app's own colours (Codex). Wallpaper colours used to be on
        // by default; switch them off once so everyone sees the new design, and keep any
        // later choice.
        if (!prefs.getBoolean("codexColours", false)) {
            prefs.edit().putBoolean("dynamicColor", false).putBoolean("codexColours", true).apply()
        }
        val d = Settings(verseText = defaultVerseLang(), glossLang = defaultGlossLang())
        return Settings(
            // Before 1.2 the choice was a language ("verseLang"); those values are still valid keys.
            verseText = prefs.getString("verseText", null) ?: prefs.getString("verseLang", null) ?: d.verseText,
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
            journeyStory = prefs.getBoolean("journeyStory", d.journeyStory),
            mapHills = prefs.getBoolean("mapHills", d.mapHills),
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
