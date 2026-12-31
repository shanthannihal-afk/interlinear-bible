package org.openinterlinear.bible.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.openinterlinear.bible.data.Word

class DisplayTest {
    private fun word(lang: Char, text: String, morph: String, type: String = "L", editions: Int? = null) =
        Word(1, lang, text, null, null, "", null, morph, editions, type, null)

    @Test
    fun greekIsSpokenInMonotonicForm() {
        // οὕτως γὰρ ἠγάπησεν → breathings dropped, grave/circumflex become tonos
        assertEquals("ούτως", Display.speakable("οὕτως", 'G'))
        assertEquals("γάρ", Display.speakable("γὰρ", 'G'))
        assertEquals("μονογενή", Display.speakable("μονογενῆ", 'G'))
        // iota subscript and punctuation removed
        assertEquals("αρχή", Display.speakable("ἀρχῇ,", 'G'))
        assertEquals("λόγος", Display.speakable("λόγος.", 'G'))
    }

    @Test
    fun hebrewIsSpokenWithoutAccentsOrPunctuation() {
        // הָ/אָֽרֶץ\׃ → separators, sof pasuq and cantillation removed, vowels kept
        assertEquals(
            "הָאָֽרֶץ",
            Display.speakable("הָ/אָֽרֶץ\\׃", 'H'),
        )
        // עַל־ (with maqaf) → עַל
        assertEquals("עַל", Display.speakable("עַל\\־", 'H'))
    }

    @Test
    fun greekParagraphMarksAreNotShown() {
        assertEquals("αὐτήν.", Display.original(word('G', "αὐτήν.¶", "P-ASF"), cantillation = false)) // Mat 1:19
        assertEquals("αυτήν", Display.speakable("αὐτήν.¶", 'G'))
    }

    @Test
    fun hebrewSeparatorsAreRemoved() {
        // הָ/אָֽרֶץ\׃  (Gen 1:1, "the earth" + sof pasuq)
        val w = word('H', "הָ/אָֽרֶץ\\׃", "HTd/Ncfsa")
        assertEquals("הָאָֽרֶץ׃", Display.original(w, cantillation = true))
    }

    @Test
    fun cantillationIsStrippedButVowelsKept() {
        // בָּרָ֣א: qamats (05B8) kept, munach accent (05A3) removed
        val w = word('H', "בָּרָ֣א", "HVqp3ms")
        assertEquals("בָּרָא", Display.original(w, cantillation = false))
        assertEquals(w.text, Display.original(w, cantillation = true))
    }

    @Test
    fun glossSlashesBecomeSpaces() {
        assertEquals("in beginning", Display.gloss("in/ beginning"))
        assertEquals("sons his", Display.gloss("sons/ his"))
        assertEquals("[The] book", Display.gloss("[The] book"))
        assertEquals("rest(s)", Display.gloss("rest<s>"))
        assertEquals("and (obj.)", Display.gloss("and/ <obj.>"))
    }

    @Test
    fun hebrewMorphSegmentsGetLanguagePrefix() {
        assertEquals(listOf("HR", "HNcfsa"), Display.morphSegments(word('H', "", "HR/Ncfsa")))
        assertEquals(listOf("HPi", "HR", "HSp2mp"), Display.morphSegments(word('H', "", "HPi//R/Sp2mp")))
        assertEquals(listOf("AC", "ANcmsa"), Display.morphSegments(word('A', "", "AC/Ncmsa")))
    }

    @Test
    fun greekCompoundMorphIsSplit() {
        assertEquals(listOf("CONJ", "I-NSN"), Display.morphSegments(word('G', "", "CONJ + I-NSN")))
        assertEquals(listOf("N-NSF"), Display.morphSegments(word('G', "", "N-NSF")))
    }

    @Test
    fun lexiconRefTagsAreRemoved() {
        assertEquals("see Luk.4:34.", Display.lexiconHtml("see <ref='Luk.4.34.'>Luk.4:34.</ref>"))
    }

    @Test
    fun sourceDescribesEditionsAndVariants() {
        assertEquals(
            WordSource.Editions("Textus Receptus, Byzantine"),
            Display.source(word('G', "", "N-NSF", "K", 64 or 128)),
        )
        assertNull(Display.source(word('H', "", "HR")))
        assertEquals(WordSource.Septuagint, Display.source(word('H', "", "HR", type = "X")))
        assertEquals(WordSource.Qere, Display.source(word('H', "", "HR", type = "Q(K)")))
    }
}
