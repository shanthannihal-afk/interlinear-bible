package org.openinterlinear.bible.data

/** Verse ids are BBCCCVVV, matching the data pipeline. Verse 0 = Psalm title. */
object Ref {
    fun id(book: Int, chapter: Int, verse: Int) = book * 1_000_000 + chapter * 1000 + verse
    fun book(id: Int) = id / 1_000_000
    fun chapter(id: Int) = id / 1000 % 1000
    fun verse(id: Int) = id % 1000
}

data class Book(val id: Int, val name: String, val testament: String, val chapters: Int)

data class Word(
    val id: Long,
    /** H = Hebrew, A = Aramaic, G = Greek */
    val lang: Char,
    /** Hebrew keeps "/" between morphemes and "\" before punctuation; see Display. */
    val text: String,
    val translit: String?,
    /** Pronunciation guide: syllables joined by "·", stressed syllable in capitals. */
    val pron: String?,
    val gloss: String,
    val strongs: String?,
    val morph: String,
    /** Greek only: bitmask of editions containing this word, see [Edition]. */
    val editions: Int?,
    val type: String,
    val note: String?,
    /** Contextual meaning in this verse (UBS semantic dictionary), if matched. */
    val sense: Int? = null,
    /** A second possible meaning, when the dictionary lists two for this occurrence. */
    val sense2: Int? = null,
) {
    val isHebrew get() = lang == 'H' || lang == 'A'
}

/** One meaning of a word, from the UBS semantic dictionaries (English), plus its translation if any. */
data class Sense(
    val id: Int,
    val entry: String,
    val lemma: String,
    val domain: String?,
    val definition: String?,
    val glosses: String?,
    val comment: String?,
    val occurrences: Int,
    val translation: SenseTranslation? = null,
)

/** A sense in the reader's language. */
data class SenseTranslation(
    val definition: String?,
    val glosses: String?,
    val comment: String?,
    val domain: String?,
    /** "ubs" = official UBS edition, "machine" = machine translation not yet reviewed, "reviewed". */
    val source: String,
    /** The machine translation tool, e.g. "IndicTrans2 (AI4Bharat)". */
    val translator: String?,
) {
    val isMachine get() = source == "machine"
}

data class Verse(val id: Int, val altRef: String?, val text: String?, val words: List<Word>) {
    val number get() = Ref.verse(id)
}

data class LexiconEntry(
    val strongs: String,
    val lemma: String,
    val translit: String?,
    val morph: String?,
    val gloss: String,
    val definition: String?,
    val relation: String?,
)

data class Parsing(val code: String, val summary: String, val detail: String, val meaning: String?)

data class WordDetails(
    val word: Word,
    val lexicon: LexiconEntry?,
    val parsing: List<Parsing>,
    val occurrences: Int,
    /** The meaning(s) in this verse; empty if the occurrence isn't tagged. */
    val senses: List<Sense> = emptyList(),
    /** The word's other meanings (or all of them, when [senses] is empty). */
    val otherSenses: List<Sense> = emptyList(),
    /** Another word's meaning whose note discusses this word (e.g. ἀγαπάω's note on φιλέω). */
    val relatedNote: Sense? = null,
) {
    /** Every sense shown, for deciding which translation label to display. */
    val allSenses get() = senses + otherSenses + listOfNotNull(relatedNote)
}

data class SearchHit(val verseId: Int, val text: String)

/** A related verse or passage: [start]..[end] are verse ids, [label] e.g. "Romans 5:8–10". */
data class CrossRef(val start: Int, val end: Int, val label: String, val text: String)

data class SourceInfo(val name: String, val license: String, val url: String, val usage: String)

/** The English Bible in the core database. */
const val BSB_NAME = "Berean Standard Bible"

/**
 * A complete Bible the reader can show beside the interlinear: the BSB ("en", in the
 * core database), a language pack's text ("te", "es"…) or an extra Bible ("en-kjv",
 * "te-otcv"…, text-<key>.db). [short] is the label on its chip ("KJV").
 */
data class VerseTextInfo(
    val key: String,
    val lang: String,
    val short: String,
    val translation: String,
    val license: String,
    val copyright: String,
    val url: String,
)

/** A downloadable/bundled language pack (pack-<lang>.db). */
data class PackInfo(
    val lang: String,
    val name: String,
    val translation: String,
    val license: String,
    val copyright: String,
    val url: String,
    val hasVerses: Boolean,
    val hasGlosses: Boolean,
    /** Has translated dictionary meanings (sense_text). */
    val hasMeanings: Boolean,
)

enum class Edition(val bit: Int, val label: String) {
    NA28(1, "Nestle-Aland 28"),
    NA27(2, "Nestle-Aland 27"),
    TYNDALE(4, "Tyndale House GNT"),
    SBL(8, "SBL GNT"),
    WH(16, "Westcott-Hort"),
    TREGELLES(32, "Tregelles"),
    TR(64, "Textus Receptus"),
    BYZ(128, "Byzantine"),
    ;

    companion object {
        fun from(mask: Int) = entries.filter { mask and it.bit != 0 }
    }
}
