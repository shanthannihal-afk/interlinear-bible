package org.openinterlinear.bible

import java.text.NumberFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class OwnTextsTest {
    @Test
    fun `numbers have the same digits in every language`() {
        for (lang in listOf("en", "te", "hi", "ta", "es", "bn", "mr", "as", "ur", "or")) {
            val text = NumberFormat.getIntegerInstance(OwnTexts.numbers(lang)).format(1234)
            assertEquals(lang, "1234", text.filter { it.isDigit() })
        }
    }
}
