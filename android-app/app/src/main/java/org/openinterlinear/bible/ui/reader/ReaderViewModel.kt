package org.openinterlinear.bible.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.openinterlinear.bible.AppLanguage
import org.openinterlinear.bible.data.BibleRepository
import org.openinterlinear.bible.data.Book
import org.openinterlinear.bible.data.PackInfo
import org.openinterlinear.bible.data.VerseTextInfo
import org.openinterlinear.bible.data.Position
import org.openinterlinear.bible.data.SettingsStore
import org.openinterlinear.bible.data.Verse
import org.openinterlinear.bible.data.Word
import org.openinterlinear.bible.data.WordDetails

data class ReaderState(
    val position: Position,
    val title: String = "",
    val verses: List<Verse> = emptyList(),
    /** Cross-references per verse id, for the link marks. */
    val crossRefs: Map<Int, Int> = emptyMap(),
    /** Book name alone, for the chapter header and footer. */
    val bookName: String = "",
    /** The Bible the verses are from: the chosen one, or another where that has not this book. */
    val textKey: String = "",
    /** The chapters either side and their names ("Genesis 2"), for the footer; null at the ends of the Bible. */
    val previous: Pair<Position, String>? = null,
    val next: Pair<Position, String>? = null,
    val loading: Boolean = true,
)

class ReaderViewModel(
    private val repository: BibleRepository,
    private val settingsStore: SettingsStore,
    book: Int,
    chapter: Int,
    /** Verse to scroll to when the screen first opens; 0 = top. */
    val initialVerse: Int,
    /**
     * Opened from a link to a verse. Looking up a verse does not move the place to continue
     * reading from; turning the page there does, as the reader has then gone on reading.
     */
    private val visit: Boolean,
    /** Goes up when a Bible is downloaded or removed ([org.openinterlinear.bible.data.BibleDownloads.changes]). */
    bibleChanges: kotlinx.coroutines.flow.Flow<Int>,
) : ViewModel() {
    val initialPosition = Position(book, chapter)
    private val position = MutableStateFlow(initialPosition)
    private val language = MutableStateFlow("en")
    private var books: List<Book> = emptyList()

    // Only settings that change the loaded data trigger a reload; display settings
    // (text size, theme, rows shown…) are read directly by the UI.
    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<ReaderState> = combine(
        position,
        settingsStore.state.map { it.dataKey }.distinctUntilChanged(),
        language,
    ) { pos, _, lang -> pos to lang }
        .mapLatest { (pos, lang) ->
            books = repository.books(lang)
            val name = books.getOrNull(pos.book - 1)?.name.orEmpty()
            val settings = settingsStore.state.value
            val textKey = repository.textFor(settings.verseText, pos.book, lang)
            val verses = repository.chapter(pos.book, pos.chapter, settings.copy(verseText = textKey))
            val xrefs = repository.crossRefCounts(pos.book, pos.chapter)
            fun labelled(p: Position?) = p?.let { it to "${books.getOrNull(it.book - 1)?.name.orEmpty()} ${it.chapter}" }
            ReaderState(pos, "$name ${pos.chapter}", verses, xrefs, name, textKey, labelled(step(pos, -1)), labelled(step(pos, +1)), loading = false)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReaderState(initialPosition))

    private val _packs = MutableStateFlow<List<PackInfo>>(emptyList())
    /** Bundled language packs, for the languages the reader can switch between. */
    val packs: StateFlow<List<PackInfo>> = _packs.asStateFlow()

    private val _verseTexts = MutableStateFlow<List<VerseTextInfo>>(emptyList())
    /** Every complete Bible the reader can show (BSB, KJV, the Telugu IRV…). */
    val verseTexts: StateFlow<List<VerseTextInfo>> = _verseTexts.asStateFlow()

    /** Language the word sheet shows meanings in: the reader's choice, else the app language, else English. */
    val meaningLang: StateFlow<String> = combine(settingsStore.state, language, _packs) { s, ui, packs ->
        val wanted = s.meaningLang ?: ui
        // Until the packs are listed, trust the choice; a language without meanings shows English anyway.
        if (wanted == "en" || packs.isEmpty() || packs.any { it.lang == wanted && it.hasMeanings }) wanted else "en"
    }.stateIn(viewModelScope, SharingStarted.Eagerly, "en")

    private val _selected = MutableStateFlow<WordDetails?>(null)
    val selected: StateFlow<WordDetails?> = _selected.asStateFlow()

    init {
        // Listed in the app's own language order (తెలుగు, हिन्दी, தமிழ், Español), not by code.
        viewModelScope.launch {
            bibleChanges.collect { _packs.value = repository.packs().sortedBy { AppLanguage.supported.indexOf(it.lang).takeIf { i -> i >= 0 } ?: Int.MAX_VALUE } }
        }
        viewModelScope.launch {
            bibleChanges.collect { _verseTexts.value = repository.verseTextOptions() }
        }
    }

    /** UI language, for book names in the title. */
    fun setLanguage(lang: String) {
        language.value = lang
    }

    fun select(word: Word) {
        viewModelScope.launch { _selected.value = repository.wordDetails(word, meaningLang.value) }
    }

    /** Shows meanings in [lang] from now on, including the word that is open. */
    fun setMeaningLanguage(lang: String) {
        settingsStore.update { it.copy(meaningLang = lang) }
        val open = _selected.value ?: return
        viewModelScope.launch { _selected.value = repository.wordDetails(open.word, lang) }
    }

    fun dismissWord() {
        _selected.value = null
    }

    private var turned = false

    fun next() = turnTo(step(position.value, +1))

    fun previous() = turnTo(step(position.value, -1))

    fun open(book: Int, chapter: Int) = turnTo(Position(book, chapter))

    private fun turnTo(to: Position?) {
        if (to == null) return
        turned = true
        position.value = to
    }

    /** [verse] of [at] is at the top of the page: the place to continue from. */
    fun readingAt(at: Position, verse: Int) {
        if (visit && !turned && settingsStore.lastPosition.value != null) return
        settingsStore.saveLastPosition(at.book, at.chapter, verse)
    }

    /** The chapter [by] steps away (±1), crossing into the next or previous book. */
    private fun step(from: Position, by: Int): Position? {
        val (book, chapter) = from
        return if (by > 0) {
            val chapters = books.getOrNull(book - 1)?.chapters ?: return null
            when {
                chapter < chapters -> Position(book, chapter + 1)
                book < books.size -> Position(book + 1, 1)
                else -> null
            }
        } else {
            when {
                chapter > 1 -> Position(book, chapter - 1)
                book > 1 -> Position(book - 1, books.getOrNull(book - 2)?.chapters ?: return null)
                else -> null
            }
        }
    }
}
