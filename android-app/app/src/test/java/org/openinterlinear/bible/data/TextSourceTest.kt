package org.openinterlinear.bible.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TextSourceTest {
    @Test
    fun namesOfTextFiles() {
        assertEquals(listOf("en-kjv", "en-web"), BibleDatabase.keysIn("texts-en-kjv_en-web.txt.br"))
        assertEquals(listOf("te-otcv"), BibleDatabase.keysIn("text-te-otcv.txt.br"))
        assertEquals(emptyList<String>(), BibleDatabase.keysIn("pack-te.db.br"))
    }

    /** Every Bible in the APK begins with its own meta line and holds the whole Bible. */
    @Test
    fun bundledTexts() {
        val texts = File("bible-data").listFiles().orEmpty().flatMap { f ->
            val keys = BibleDatabase.keysIn(f.name)
            keys.mapIndexed { i, key -> key to TextSource({ f.inputStream() }, i, keys.size) }
        }
        assertEquals(setOf("en-kjv", "en-web", "en-lsv", "te-otcv"), texts.map { it.first }.toSet())
        for ((key, source) in texts) source.lines { all ->
            val lines = all.toList()
            assertTrue(key, "\"key\":\"$key\"" in lines.first())
            assertTrue("$key ${lines.size}", lines.size > 30_900)   // a few verses are joined in some
            assertTrue(key, lines[1].startsWith("1001001\t"))
            assertTrue(key, lines.drop(1).none { "\u0004" in it || it.startsWith("{") })
        }
    }

    /** Verses go to their own numbers, left out ones disappear, new ones are added. */
    @Test
    fun correctedNumbers() {
        val fix = Corrections(
            drop = setOf(5), moves = listOf(Corrections.Move(2..3, 1), Corrections.Move(9..9, -8)), texts = mapOf(2 to "new", 5 to "whole"),
        )
        val sent = sequenceOf(2 to "b", 3 to "c", 5 to "half", 6 to "f", 9 to "a")
        assertEquals(mapOf(1 to "a", 2 to "new", 3 to "b", 4 to "c", 5 to "whole", 6 to "f"), fix.apply(sent).toMap().toSortedMap())
    }
}
