package org.openinterlinear.bible

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class AppLanguageTest {
    @Before
    fun names() {
        AppLanguage.ofBibles = mapOf(
            "mr" to AppLanguage.Name("मराठी", "Marathi"),
            "lbm" to AppLanguage.Name("", "Lodhi"),
        )
    }

    @After
    fun forget() {
        AppLanguage.ofBibles = emptyMap()
    }

    @Test
    fun `the names of the Bibles' languages come from their list`() {
        assertEquals("मराठी", AppLanguage.nativeName("mr"))
        assertEquals("Lodhi", AppLanguage.nativeName("lbm"))
        assertEquals("Marathi", AppLanguage.nameIn("mr", "en"))
        // Android does not know it in Telugu.
        assertEquals("Lodhi", AppLanguage.nameIn("lbm", "te"))
    }

    @Test
    fun `a language of the app needs no list`() {
        assertEquals("Español", AppLanguage.nativeName("es"))
        assertEquals("Spanish", AppLanguage.nameIn("es", "en"))
    }
}
