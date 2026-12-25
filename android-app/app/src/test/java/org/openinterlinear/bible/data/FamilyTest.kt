package org.openinterlinear.bible.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FamilyTest {
    private fun person(id: Int, name: String, parent: Int?, y: Int, line: Int = 0, sex: Char = 'm', english: String = name, verses: Int = 1) = Person(
        id = id, name = name, englishName = english, aka = null, sex = sex, unnamed = false, role = null, era = null, tribe = null,
        brief = null, briefInEnglish = false, verses = verses, firstVerse = null, parent = parent, link = 0, x = 0f, y = y.toFloat(), placed = true,
        branch = 0, line = line, lived = null, fatherAt = null, bornAm = null, kingdom = null, reignFrom = null, reignTo = null,
        reignApprox = false, found = null,
    )

    // Adam → Cain, Seth (and Abel); Seth → Enosh. Eve is Adam's wife.
    private val family = Family(
        people = listOf(
            person(1, "ఆదాము", null, 0, line = 1, english = "Adam", verses = 30),
            person(2, "కయీను", 1, 1, english = "Cain"),
            person(3, "హేబెలు", 1, 1, english = "Abel"),
            person(4, "షేతు", 1, 1, line = 1, english = "Seth"),
            person(5, "ఎనోషు", 4, 2, line = 1, english = "Enosh"),
            person(6, "హవ్వ", null, 0, sex = 'f', english = "Eve"),
            person(7, "అదా", null, 0, sex = 'f', english = "Adah"),
        ),
        kin = listOf(Kin(1, 2, 0), Kin(1, 3, 0), Kin(1, 4, 0), Kin(6, 2, 0), Kin(6, 4, 0), Kin(4, 5, 0)),
        spouses = listOf(Spouse(1, 6, 0)),
        lines = emptyList(),
        texts = mapOf("found.x" to "note"),
    )

    @Test
    fun ancestorsRunFromAdamToTheParent() {
        assertEquals(listOf("Adam", "Seth"), family.ancestors(5).map { it.englishName })
        assertTrue(family.ancestors(1).isEmpty())
    }

    @Test
    fun siblingsShareAParentButNotThemselves() {
        assertEquals(setOf("Abel", "Seth"), family.siblings(2).map { it.englishName }.toSet())
    }

    @Test
    fun spousesAreFoundFromEitherSide() {
        assertEquals("Eve", family.spouses(1).single().first.englishName)
        assertEquals("Adam", family.spouses(6).single().first.englishName)
    }

    @Test
    fun searchMatchesEitherLanguageAndRanksExactNamesFirst() {
        assertEquals("Seth", family.search("seth").first().englishName)
        assertEquals("Seth", family.search("షేతు").first().englishName)
        // "Ad" starts Adam and Adah; Adam is mentioned more often.
        assertEquals(listOf("Adam", "Adah"), family.search("ad").map { it.englishName })
        assertTrue(family.search("  ").isEmpty())
    }

    @Test
    fun lineFlagsAreReadAsBits() {
        assertTrue(family[5].onLine)
        assertFalse(family[2].onLine)
        assertEquals(1, family[1].generation)
        assertTrue(Kin(1, 2, Kin.UNCERTAIN).uncertain)
        assertFalse(Kin(1, 2, Kin.DISTANT).uncertain)
    }
}
