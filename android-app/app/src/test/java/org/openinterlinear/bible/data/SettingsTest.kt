package org.openinterlinear.bible.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsTest {
    private val texts = setOf("en", "en-kjv", "te", "te-otcv", "hi", "ta", "es")
    private val glosses = setOf("es")
    private fun Settings.to(from: String, to: String, last: String? = null) = followLanguage(from, to, texts, glosses, last)

    @Test
    fun theBibleFollowsTheAppsLanguageAndBack() {
        val telugu = Settings(verseText = "en").to("en", "te")
        assertEquals("te", telugu.verseText)
        assertEquals("en", telugu.to("te", "en", last = "en").verseText)
    }

    @Test
    fun theBibleLastReadInALanguageComesBack() {
        val telugu = Settings(verseText = "en-kjv").to("en", "te", last = "te-otcv")
        assertEquals("te-otcv", telugu.verseText)
        assertEquals("en-kjv", telugu.to("te", "en", last = "en-kjv").verseText)
        // A Bible removed since then falls back to the language's first one.
        assertEquals("en", telugu.to("te", "en", last = "en-asv").verseText)
    }

    @Test
    fun aBibleChosenInAnotherLanguageStays() {
        assertEquals("te", Settings(verseText = "te").to("en", "hi").verseText)
        assertEquals("en-kjv", Settings(verseText = "en-kjv").to("te", "hi").verseText)
    }

    @Test
    fun wordGlossesFollowWhereThereAreSome() {
        val spanish = Settings(glossLang = "en").to("te", "es")
        assertEquals("es", spanish.glossLang)
        assertEquals("en", spanish.to("es", "te").glossLang)
    }
}
