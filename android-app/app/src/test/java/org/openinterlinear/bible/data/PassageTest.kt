package org.openinterlinear.bible.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PassageTest {
    @Test
    fun aVerseByItselfHasNoLoneQuotationMark() {
        assertEquals("You shall not murder.", withoutLoneMarks("“You shall not murder."))
        assertEquals("You shall not covet.", withoutLoneMarks("You shall not covet.”"))
        assertEquals("“You shall not steal.”", withoutLoneMarks("“You shall not steal.”"))
    }

    @Test
    fun marksInsideThePassageStay() {
        assertEquals("Then God said, “Let there be light,” and there was light.", withoutLoneMarks("Then God said, “Let there be light,” and there was light."))
        assertEquals("The LORD said to Moses, “Say to them", withoutLoneMarks("The LORD said to Moses, “Say to them"))
        assertEquals("", withoutLoneMarks("“"))
    }
}
