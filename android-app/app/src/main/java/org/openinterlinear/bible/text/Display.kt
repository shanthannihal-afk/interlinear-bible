package org.openinterlinear.bible.text

import java.text.Normalizer
import org.openinterlinear.bible.data.Edition
import org.openinterlinear.bible.data.Word

/** Turns stored word data into display text. Pure functions; unit-tested. */
object Display {
    /** Hebrew cantillation accents (te'amim). Vowel points are kept. */
    private val ACCENTS = Regex("[֑-֯]")
    private val GLOSS_SPLIT = Regex("""/\s*""")
    private val REF_TAG = Regex("""</?ref[^>]*>""")

    /**
     * Original word without morpheme ("/") and punctuation ("\") separators, or the "¶" that
     * marks a new paragraph in the Greek text: the reader shows one verse at a time anyway.
     */
    fun original(word: Word, cantillation: Boolean): String {
        val plain = word.text.replace("/", "").replace("\\", "").replace("¶", "").trim()
        return if (word.isHebrew && !cantillation) plain.replace(ACCENTS, "") else plain
    }

    /** "in/ beginning" -> "in beginning", and what English does without in round brackets: "rest<s>" -> "rest(s)". */
    fun gloss(gloss: String): String = gloss.replace(GLOSS_SPLIT, " ").replace('<', '(').replace('>', ')').trim()

    /**
     * Morphology codes for each element of the word, as keys of the morph table.
     * Hebrew: "HR/Ncfsa" -> [HR, HNcfsa] (only the first segment carries the
     * language letter). Greek compounds: "CONJ + I-NSN" -> [CONJ, I-NSN].
     */
    fun morphSegments(word: Word): List<String> {
        if (word.morph.isEmpty()) return emptyList()
        if (!word.isHebrew) return word.morph.split(" + ")
        val parts = word.morph.split('/')
        val first = parts.first()
        return listOf(first) + parts.drop(1).filter { it.isNotEmpty() }.map { first.take(1) + it }
    }

    private val HEBREW_PUNCTUATION = Regex("[־׀׃׆׳״]")
    private val GREEK_DROP = Regex("[̓̔̄̆ͅ᾽᾿’ʼ']")
    private val GREEK_ACCENTS = Regex("[̀͂]")
    private val NOT_LETTER = Regex("""[^\p{L}\p{M}\s]""")
    private val SPACES = Regex("""\s+""")

    /**
     * Text for a text-to-speech voice. Hebrew: no cantillation or punctuation.
     * Greek: converted to the modern single-accent system, since Greek voices
     * don't understand polytonic breathings, grave or circumflex accents.
     */
    fun speakable(text: String, lang: Char): String {
        val plain = text.split(' ').joinToString(" ") { it.substringBefore('\\') }.replace("/", "")
        val cleaned = if (lang == 'G') {
            val nfd = Normalizer.normalize(plain, Normalizer.Form.NFD)
                .replace(GREEK_DROP, "")
                .replace(GREEK_ACCENTS, "́")
            Normalizer.normalize(nfd, Normalizer.Form.NFC)
        } else {
            plain.replace(ACCENTS, "").replace(HEBREW_PUNCTUATION, " ")
        }
        return cleaned.replace(NOT_LETTER, "").replace(SPACES, " ").trim()
    }

    /** Lexicon HTML with STEPBible's custom <ref='…'> tags removed. */
    fun lexiconHtml(html: String): String = REF_TAG.replace(html, "")

    /** Where the word comes from, when that is worth telling the reader. */
    /** Lexicon pages for a Strong's number ("G0025", "H0430G") on well-known study sites. */
    fun studyLinks(strongs: String): List<Pair<String, String>> {
        val m = Regex("""^([GH])0*(\d+)""").find(strongs) ?: return emptyList()
        val (t, n) = m.destructured
        val greek = t == "G"
        return listOf(
            "STEPBible" to "https://www.stepbible.org/?q=strong=$t${n.padStart(4, '0')}",
            "BibleHub" to "https://biblehub.com/${if (greek) "greek" else "hebrew"}/$n.htm",
            "Blue Letter Bible" to "https://www.blueletterbible.org/lexicon/${t.lowercase()}$n/kjv/${if (greek) "tr" else "wlc"}/0-1/",
        )
    }

    fun source(word: Word): WordSource? = when {
        word.editions != null -> WordSource.Editions(Edition.from(word.editions).joinToString(", ") { it.label })
        word.type.startsWith("Q") -> WordSource.Qere
        word.type.startsWith("R") -> WordSource.Restored
        word.type.startsWith("X") -> WordSource.Septuagint
        else -> null
    }
}

/** Manuscript source of a word; the UI turns it into translated text. */
sealed interface WordSource {
    /** Greek editions containing the word (edition names are proper names, not translated). */
    data class Editions(val names: String) : WordSource
    /** Hebrew Qere: the scribes' marginal reading. */
    data object Qere : WordSource
    /** Restored from a parallel passage. */
    data object Restored : WordSource
    /** Extra text preserved in the Septuagint. */
    data object Septuagint : WordSource
}
