package org.openinterlinear.bible.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TypedReferenceTest {
    private val english = listOf(
        "Genesis", "Exodus", "Leviticus", "Numbers", "Deuteronomy", "Joshua", "Judges", "Ruth", "1 Samuel", "2 Samuel",
        "1 Kings", "2 Kings", "1 Chronicles", "2 Chronicles", "Ezra", "Nehemiah", "Esther", "Job", "Psalms", "Proverbs",
        "Ecclesiastes", "Song of Songs", "Isaiah", "Jeremiah", "Lamentations", "Ezekiel", "Daniel", "Hosea", "Joel", "Amos",
        "Obadiah", "Jonah", "Micah", "Nahum", "Habakkuk", "Zephaniah", "Haggai", "Zechariah", "Malachi",
        "Matthew", "Mark", "Luke", "John", "Acts", "Romans", "1 Corinthians", "2 Corinthians", "Galatians", "Ephesians",
        "Philippians", "Colossians", "1 Thessalonians", "2 Thessalonians", "1 Timothy", "2 Timothy", "Titus", "Philemon",
        "Hebrews", "James", "1 Peter", "2 Peter", "1 John", "2 John", "3 John", "Jude", "Revelation",
    )
    private val telugu = english.toMutableList().also {
        it[0] = "ఆదికాండం"; it[18] = "కీర్తనలు"; it[42] = "యోహాను సువార్త"; it[45] = "1 కొరింతీయులకు"; it[61] = "1 యోహాను"
    }
    private val spanish = english.toMutableList().also { it[0] = "Génesis"; it[42] = "Juan"; it[61] = "1 Juan" }
    private val chapters = ReadingPlan.CHAPTERS.toList()

    private fun at(text: String, vararg names: List<String> = arrayOf(english)) =
        TypedReference.parse(text, names.toList(), chapters)?.let { Triple(it.book, it.chapter, it.verse) }

    @Test
    fun bookChapterAndVerse() {
        assertEquals(Triple(43, 3, 16), at("John 3:16"))
        assertEquals(Triple(43, 3, 16), at("  john 3.16 "))
        assertEquals(Triple(43, 3, 16), at("john 3 16"))
        assertEquals(Triple(43, 3, 16), at("John 3:16-18"))
        assertEquals(Triple(1, 1, 0), at("genesis 1"))
        assertEquals(Triple(22, 2, 0), at("Song of Songs 2"))
    }

    @Test
    fun numberedBooksAndShortForms() {
        assertEquals(Triple(46, 13, 4), at("1 cor 13:4"))
        assertEquals(Triple(46, 13, 0), at("1Cor. 13"))
        assertEquals(Triple(62, 4, 8), at("1 John 4:8"))
        assertEquals(Triple(62, 4, 8), at("1jn 4:8"))
        assertEquals(Triple(19, 23, 0), at("Psalm 23"))
        assertEquals(Triple(43, 1, 1), at("jn 1:1"))
        assertEquals(Triple(59, 2, 0), at("jas 2"))
        assertEquals(Triple(66, 3, 20), at("Revelations 3:20"))
    }

    @Test
    fun otherLanguagesAndTheirDigits() {
        assertEquals(Triple(43, 3, 16), at("యోహాను 3:16", telugu, english))
        assertEquals(Triple(43, 3, 16), at("యోహాను ౩:౧౬", telugu, english))
        assertEquals(Triple(62, 4, 0), at("1 యోహాను 4", telugu, english))
        assertEquals(Triple(1, 1, 1), at("ఆదికాండము 1:1", telugu, english))
        assertEquals(Triple(43, 3, 16), at("John 3:16", telugu, english)) // English works in any language
        assertEquals(Triple(1, 1, 0), at("genesis 1", spanish, english))
    }

    @Test
    fun oneChapterBooks() {
        assertEquals(Triple(65, 1, 5), at("Jude 5"))
        assertEquals(Triple(65, 1, 5), at("Jude 1:5"))
        assertEquals(Triple(65, 1, 0), at("Jude 1"))
    }

    @Test
    fun aBookAloneIsOnlyASuggestion() {
        assertEquals(false, TypedReference.parse("Ruth", listOf(english), chapters)?.exact)
        assertEquals(true, TypedReference.parse("Ruth 1", listOf(english), chapters)?.exact)
    }

    @Test
    fun wordsAndStrongsNumbersAreNotPlaces() {
        for (text in listOf("love", "in the beginning", "H430", "G26", "g3056", "λόγος", "שָׁלוֹם", "", "3:16", "John 99", "Johnathan 3")) {
            assertNull(text, at(text))
        }
    }
}
