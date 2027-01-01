package org.openinterlinear.bible.data

import java.text.Normalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A page of the app that Search offers above the verses: [route] opens it. [words] are other names it is found by.
 * A [quiet] one, such as a single law, comes after those that are about what was looked for.
 */
class Page(val route: String, val kind: Kind, val name: String, val about: String, words: String = "", private val quiet: Boolean = false) {
    enum class Kind { TOPIC, PERSON, OBJECT, RECORD, PLACE, JOURNEY, LAW, FIND, EVIDENCE, GUIDE }

    private val title = wordsOf(name)
    private val other = wordsOf(words)
    private val all = title + other + wordsOf(about)

    /** How well it fits [looked], the words that are looked for; 0 if one of them is missing. */
    fun fits(looked: List<String>): Int {
        fun List<String>.have() = looked.all { l -> any { it.startsWith(l) } }
        return when {
            looked.isEmpty() || !all.have() -> 0
            quiet -> 1
            title == looked || other == looked -> 5
            title.size >= looked.size && looked.indices.all { title[it].startsWith(looked[it]) } -> 4
            title.have() -> 3
            other.have() -> 2
            else -> 1
        }
    }

    companion object {
        private val ACCENTS = Regex("[\\u0300-\\u036f]")
        private val BETWEEN = Regex("[^\\p{L}\\p{M}\\p{Nd}]+")
        private val POSSESSIVE = Regex("[’'‘]s\\b")
        /** Small words that say nothing about what is looked for. */
        private val SMALL = setOf("the", "of", "a", "an", "and", "in", "el", "la", "los", "las", "de", "del", "y", "en")

        /** The words of [s] without capitals, accents (the vowels of the Indian scripts stay) and a plural s. */
        fun wordsOf(s: String): List<String> {
            val plain = Normalizer.normalize(s.replace(POSSESSIVE, ""), Normalizer.Form.NFD).replace(ACCENTS, "").lowercase()
            val words = plain.split(BETWEEN).filter { it.isNotEmpty() }
            return words.filterNot { it in SMALL }.ifEmpty { words }.map { if (it.length > 3 && it.last() == 's') it.dropLast(1) else it }
        }

        /** The pages for [query], the best first. Nothing for a single letter or a number. */
        fun find(pages: List<Page>, query: String): List<Page> {
            val looked = wordsOf(query)
            if (looked.sumOf { it.length } < 2 || looked.all { w -> w.all { it.isDigit() } }) return emptyList()
            return pages.map { it to it.fits(looked) }.filter { it.second > 0 }.sortedWith(compareBy({ -it.second }, { it.first.kind })).map { it.first }
        }
    }
}

/** Every page about something that the app has, but for the [Page.Kind.TOPIC] ones, whose names belong to the screens. */
class PageStore(private val bible: BibleRepository, private val objects: ObjectStore, private val family: FamilyRepository) {
    @Volatile private var kept: Pair<String, List<Page>>? = null

    /** A language was downloaded or removed: list the pages again. */
    fun forget() {
        kept = null
    }

    suspend fun pages(lang: String): List<Page> = kept?.takeIf { it.first == lang }?.second ?: withContext(Dispatchers.Default) {
        val atlas = bible.atlas(lang); val laws = objects.laws(lang); val people = family.family(lang)
        buildList {
            for (o in objects.objects(lang)) add(Page("object/${o.key}", Page.Kind.OBJECT, o.name, o.short, o.key))
            for (r in objects.records(lang).all) {
                add(Page("record/${r.key}", Page.Kind.RECORD, r.name, if (r.where == r.name) r.text else "${r.where}. ${r.text}", quiet = r.items.isNotEmpty()))
                for (i in r.items) add(Page("record/${r.key}", Page.Kind.RECORD, i.name, "${r.name}. ${i.text}"))
            }
            for (p in atlas.places.values) {
                val landmark = p.story != null || p.note != null
                val route = if (landmark) "place/${p.key}" else "atlas?era=${atlas.mapOf(p).era.key}&place=${p.key}"
                add(Page(route, Page.Kind.PLACE, p.name, p.today, p.key))
            }
            for (m in atlas.maps) for (r in m.routes) if (!r.hidden) add(Page("atlas?era=${m.era.key}&route=${r.key}", Page.Kind.JOURNEY, r.name, m.era.name, r.key))
            for (c in laws.ten) add(Page("law/${c.number}", Page.Kind.LAW, c.title, laws.intro))
            for (t in laws.topics) {
                add(Page("law/${t.key}", Page.Kind.LAW, t.title, laws.intro))
                for (l in t.laws) add(Page("law/${t.key}", Page.Kind.LAW, l.text, t.title, quiet = true))
            }
            for (f in objects.finds(lang)) add(Page("find/${f.key}", Page.Kind.FIND, f.name, f.short))
            for (e in objects.evidence(lang)) add(Page("evidence/${e.key}", Page.Kind.EVIDENCE, e.title, e.source))
            for (g in bible.guide(lang) + bible.guide(lang, family = true)) add(Page("guide/${g.key}", Page.Kind.GUIDE, g.title, g.summary))
            for (p in people.people) if (!p.unnamed) add(Page("person/${p.id}", Page.Kind.PERSON, p.name, p.brief.orEmpty(), p.englishName))
        }.also { kept = lang to it }
    }
}
