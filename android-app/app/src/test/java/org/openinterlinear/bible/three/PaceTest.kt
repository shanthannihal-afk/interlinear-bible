package org.openinterlinear.bible.three

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaceTest {
    /** A phone that needs [whole] ms for a full picture in full detail, of which [fixed] do not depend on its size. */
    private fun Pace.turn(whole: Float, pictures: Int, fixed: Float = 2f): Float {
        var last = 0f
        repeat(pictures) {
            val s = moving
            last = fixed + (whole - fixed) * s * s / if (s == 1f) 1f else 1.5f
            took(last, s, detail = s == 1f)
        }
        return last
    }

    @Test fun aFastPhoneKeepsEveryPoint() {
        val pace = Pace()
        pace.turn(12f, 200)
        assertEquals(1f, pace.moving)
        assertEquals(1f, pace.still)
    }

    @Test fun oneSlowPictureChangesNothing() {
        val pace = Pace()
        pace.turn(12f, 5)
        pace.took(40f, 1f, detail = true)
        pace.turn(12f, 5)
        assertEquals(1f, pace.moving)
    }

    @Test fun aSlowPhoneBecomesFluentAtOnceAndStaysCalm() {
        for (whole in listOf(45f, 70f, 110f, 160f)) {
            val pace = Pace()
            assertTrue("$whole ms", pace.turn(whole, 4) <= 22f * 1.3f)
            val scales = (1..300).map { pace.turn(whole, 1); pace.moving }.takeLast(200).distinct()
            assertEquals("$whole ms: $scales", 1, scales.size)
            assertEquals("at rest in full", 1f, pace.still)
        }
    }

    @Test fun aVerySlowPhoneAlsoRestsWithFewerPoints() {
        val pace = Pace()
        pace.turn(1500f, 6)
        assertEquals(0.4f, pace.moving)
        assertTrue(pace.still < 1f)
        pace.took(1500f * pace.still * pace.still, pace.still, detail = true)
        assertTrue(pace.still < 1f)
    }

    @Test fun itSharpensAgainWhenTheModelIsLighter() {
        val pace = Pace()
        pace.turn(110f, 10)
        assertTrue(pace.moving < 1f)
        pace.turn(10f, 100)
        assertEquals(1f, pace.moving)
    }
}
