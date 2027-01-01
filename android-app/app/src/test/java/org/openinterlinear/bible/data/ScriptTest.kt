package org.openinterlinear.bible.data

import java.lang.Character.UnicodeScript
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A search goes to the chosen Bible when it is written in the same letters. */
class ScriptTest {
    @Test
    fun `the first letter tells the script`() {
        assertEquals(UnicodeScript.LATIN, scriptOf("God’s love"))
        assertEquals(UnicodeScript.LATIN, scriptOf("“Ẽ kor"))
        assertEquals(UnicodeScript.DEVANAGARI, scriptOf("1 प्रेम"))
        assertEquals(UnicodeScript.ARABIC, scriptOf("محبت"))
        // Assamese is written in Bengali letters.
        assertEquals(scriptOf("প্রেম"), scriptOf("মৰম"))
    }

    @Test
    fun `numbers have none`() = assertNull(scriptOf("144 000"))
}
