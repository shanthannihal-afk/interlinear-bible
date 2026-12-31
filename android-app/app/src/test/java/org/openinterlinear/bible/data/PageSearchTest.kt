package org.openinterlinear.bible.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.openinterlinear.bible.data.Page.Kind

class PageSearchTest {
    private val pages = listOf(
        Page("records/miracles", Kind.TOPIC, "The miracles of Jesus", "Every one that the Gospels tell of by itself, place by place"),
        Page("law", Kind.TOPIC, "The Commandments", "The Ten Commandments, and what God told Israel to do and not to do"),
        Page("person/1", Kind.PERSON, "Noah", "Built the ark"),
        Page("object/noah", Kind.OBJECT, "Noah’s ark", "The great wooden ship"),
        Page("object/ark", Kind.OBJECT, "Ark of the Covenant", "The gold-covered chest"),
        Page("place/jericho", Kind.PLACE, "యెరికో", "Tell es-Sultan", "jericho"),
        Page("law/god", Kind.LAW, "Have no other gods.", "God alone", quiet = true),
        Page("person/2", Kind.PERSON, "Zaqueo", "", "Zacchaeus"),
    )
    private fun find(q: String) = Page.find(pages, q).map { it.route }

    @Test fun `finds pages by any of their words, best first`() {
        assertEquals(listOf("records/miracles"), find("miracle"))
        assertEquals(listOf("records/miracles"), find("Miracles of Jesus"))
        assertEquals("person/1", find("noah").first())
        assertEquals("object/noah", find("Noah's ark").first())
        assertEquals(listOf("object/ark", "object/noah", "person/1"), find("ark"))
        assertEquals(listOf("law"), find("ten commandments"))
    }

    @Test fun `finds by the start of a word while it is typed, and by the English name`() {
        assertEquals("object/ark", find("ark of the cov").first())
        assertEquals(listOf("place/jericho"), find("Jericho"))
        assertEquals(listOf("place/jericho"), find("యెరి"))
        assertEquals(listOf("person/2"), find("zacch"))
    }

    @Test fun `offers nothing for a letter, a number or a word it does not have`() {
        for (q in listOf("", " ", "a", "3", "3:16", "λόγος", "ark of gold and silver")) assertTrue(q, find(q).isEmpty())
    }
}
