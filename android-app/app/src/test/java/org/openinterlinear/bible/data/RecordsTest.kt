package org.openinterlinear.bible.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordsTest {
    private val verse = IntroRef("Mark 1:21", 41001021)

    private fun record(key: String, spot: Pair<Float, Float>?, items: Int = 0) = Record(
        key, "miracles", "galilee", "jesus", key, null, "place of $key", null, spot, Record.Sure.KNOWN, emptyList(), "", listOf(verse), "", null, null, emptyList(),
        List(items) { RecordItem("$key $it", "", listOf(verse)) },
    )

    @Test
    fun whatHappenedAtOneSpotSharesAPin() {
        val topic = RecordTopic("miracles", listOf("galilee"), listOf(record("a", 1f to 2f, 3), record("b", 5f to 6f), record("c", 1f to 2f), record("nowhere", null)))
        assertEquals(listOf("a", "b"), topic.pins.map { it.key })
        // Three miracles and one record without a list of its own.
        assertEquals(listOf(4, 1), topic.pins.map { it.count })
        assertEquals("place of a", topic.pins[0].name)
    }

    @Test
    fun theMapShowsAllPinsWithRoomAroundThem() {
        val topic = RecordTopic("miracles", listOf("galilee"), listOf(record("a", 1f to 2f), record("b", 5f to 6f), record("c", 3f to 9f)))
        for (p in topic.pins) assertTrue(p.x > topic.box.left && p.x < topic.box.right && p.y > topic.box.top && p.y < topic.box.bottom)
        // A single spot still gives a box one can look at.
        val alone = RecordTopic.around(topic.pins.take(1))
        assertTrue(alone.width > 0 && alone.height > 0)
    }

    @Test
    fun recordsAreFoundByTheirKeys() {
        val all = Records(listOf(RecordTopic("miracles", listOf("galilee"), listOf(record("a", 1f to 2f, 2)))), false)
        assertNotNull(all.of("a"))
        assertNull(all.of("b"))
        assertNull(all.topic("houses"))
        assertEquals(3, all.of("a")!!.allRefs.size)
    }
}
