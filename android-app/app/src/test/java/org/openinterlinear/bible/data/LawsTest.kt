package org.openinterlinear.bible.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LawsTest {
    private fun ref(start: Int, end: Int = start) = IntroRef("$start", start, end)

    private val laws = Laws(
        "", listOf(ref(5006005)), listOf(ref(2031018)),
        listOf(
            Commandment(5, true, "Honour", ref(2020012), ref(5005016), listOf(ref(3019003)), listOf(ref(40015004, 40015006))),
            Commandment(6, false, "Do not murder", ref(2020013), ref(5005017), listOf(ref(1009005, 1009006)), listOf(ref(40005021, 40005022))),
        ),
        listOf(
            LawTopic("life", "Life", listOf(Law(true, "a railing", listOf(ref(5022008))), Law(false, "murder", listOf(ref(2020013), ref(5005017))), Law(false, "bloodshed", listOf(ref(4035033, 4035034))))),
            LawTopic("court", "Courts", listOf(Law(true, "judges", listOf(ref(5016018))), Law(false, "bribes", listOf(ref(4035034))))),
        ),
        false,
    )

    @Test
    fun countsWhatToDoAndWhatNotToDo() {
        assertEquals(listOf(1 to 2, 1 to 1), laws.topics.map { it.dos to it.donts })
        assertEquals(5, laws.all.size)
        assertEquals("Courts", laws.topic("court")!!.title)
        assertNull(laws.topic("all"))
    }

    @Test
    fun aVerseOfTheTenLeadsToTheCommandment() {
        assertEquals(listOf("6" to "Do not murder"), laws.of(2020013))
        assertEquals(listOf("6" to "Do not murder"), laws.of(5005017))
        // Also from the words of Jesus on it, in the middle of the range too.
        assertEquals(listOf("5" to "Honour"), laws.of(40015005))
    }

    @Test
    fun otherVersesLeadToTheirTopics() {
        assertEquals(listOf("life" to "Life"), laws.of(5022008))
        assertEquals(listOf("life" to "Life", "court" to "Courts"), laws.of(4035034))
        assertTrue(laws.of(43003016).isEmpty())
    }
}
