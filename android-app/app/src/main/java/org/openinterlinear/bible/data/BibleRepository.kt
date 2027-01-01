package org.openinterlinear.bible.data

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.text.Normalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.openinterlinear.bible.AppLanguage
import org.openinterlinear.bible.text.Display

class BibleRepository(private val db: BibleDatabase) {

    /** The texts of the page [name] in the downloaded language [lang] ([BibleDatabase.page]). */
    fun page(lang: String, name: String): String? = db.page(lang, name)

    /** Texts of [lang] were downloaded or removed: read them again. */
    fun forget(lang: String) {
        bookCache.remove(lang)
        eraCache.remove(lang)
        atlasCache.remove(lang)
    }

    private val bookCache = java.util.concurrent.ConcurrentHashMap<String, List<Book>>()

    /** Whether the databases are in place already, as when the phone is only turned. */
    val installed get() = db.installed

    suspend fun install() = withContext(Dispatchers.IO) { db.install() }

    /** The 66 books, named in [lang] when a language pack has book names for it. */
    suspend fun books(lang: String = "en"): List<Book> = bookCache[lang] ?: withContext(Dispatchers.IO) {
        val names = db.pack(lang)
            ?.list("SELECT book_id, name FROM book_name") { it.getInt(0) to it.getString(1) }
            ?.toMap()
            .orEmpty()
        db.core.list("SELECT id, name, testament, chapters FROM book ORDER BY id") {
            Book(it.getInt(0), names[it.getInt(0)] ?: it.getString(1), it.getString(2), it.getInt(3))
        }.also { bookCache[lang] = it }
    }

    suspend fun reference(verseId: Int, lang: String = "en"): String {
        val book = books(lang).getOrNull(Ref.book(verseId) - 1)?.name ?: "?"
        return "$book ${Ref.chapter(verseId)}:${Ref.verse(verseId)}"
    }

    /** All verses of a chapter with their words, filtered and glossed per [settings]. */
    suspend fun chapter(book: Int, chapter: Int, settings: Settings): List<Verse> = withContext(Dispatchers.IO) {
        val lo = Ref.id(book, chapter, 0)
        val hi = lo + 999
        val words = db.core.list(
            """SELECT w.id, v.verse_id, lang, text, translit, gloss, strongs, morph, editions, type, note, pron, sense, sense2
               FROM verse_words v CROSS JOIN word w ON w.id BETWEEN v.first AND v.last
               WHERE v.verse_id BETWEEN $lo AND $hi AND text <> ''
                 AND (editions IS NULL OR (editions & ${settings.ntText.mask}) <> 0)
               ORDER BY w.id"""
        ) { c ->
            c.getInt(1) to Word(
                id = c.getLong(0),
                lang = c.getString(2)[0],
                text = c.getString(3),
                translit = c.stringOrNull(4),
                pron = c.stringOrNull(11),
                gloss = c.getString(5),
                strongs = c.stringOrNull(6),
                morph = c.getString(7),
                editions = if (c.isNull(8)) null else c.getInt(8),
                type = c.getString(9),
                note = c.stringOrNull(10),
                sense = if (c.isNull(12)) null else c.getInt(12),
                sense2 = if (c.isNull(13)) null else c.getInt(13),
            )
        }
        // Word ids ascend in canonical order, so a chapter is one contiguous id range.
        val glosses = if (settings.glossLang != "en" && words.isNotEmpty()) {
            glossOverrides(settings.glossLang, words.first().second.id, words.last().second.id)
        } else {
            emptyMap()
        }
        val byVerse = words.groupBy({ it.first }, { (_, w) -> glosses[w.id]?.let { g -> w.copy(gloss = g) } ?: w })
        val texts = verseTexts(settings.verseText, lo, hi)
        db.core.list("SELECT id, alt_ref FROM verse WHERE id BETWEEN $lo AND $hi ORDER BY id") { c ->
            val id = c.getInt(0)
            Verse(id, c.stringOrNull(1), texts[id], byVerse[id].orEmpty())
        }
    }

    /** Everything shown in the word panel; meanings come with their [lang] translation when a pack has one. */
    suspend fun wordDetails(word: Word, lang: String = "en"): WordDetails = withContext(Dispatchers.IO) {
        val lexicon = word.strongs?.let { s ->
            db.core.list(
                "SELECT strongs, lemma, translit, morph, gloss, definition, relation FROM lexicon WHERE strongs = ?", s,
            ) { c ->
                LexiconEntry(c.getString(0), c.getString(1), c.stringOrNull(2), c.stringOrNull(3),
                    c.getString(4), c.stringOrNull(5), c.stringOrNull(6))
            }.firstOrNull()
        }
        val parsing = Display.morphSegments(word).map { code ->
            db.core.list("SELECT code, summary, detail, meaning FROM morph WHERE code = ?", code) { c ->
                Parsing(c.getString(0), c.getString(1), c.getString(2), c.stringOrNull(3))
            }.firstOrNull() ?: Parsing(code, code, "", null)
        }
        val occurrences = word.strongs?.let { s ->
            db.core.list("SELECT COUNT(*) FROM word WHERE strongs = ?", s) { it.getInt(0) }.first()
        } ?: 0
        val here = listOfNotNull(word.sense, word.sense2).mapNotNull { id ->
            db.core.list("SELECT $SENSE_COLUMNS FROM sense WHERE id = $id", map = ::toSense).firstOrNull()
        }
        val others = if (here.isNotEmpty()) {
            db.core.list(
                "SELECT $SENSE_COLUMNS FROM sense WHERE entry = ? AND id NOT IN (${here.joinToString { "${it.id}" }}) " +
                    "ORDER BY occurrences DESC",
                here.first().entry, map = ::toSense,
            )
        } else {
            // Not tagged here: offer all meanings of the word so the reader can judge.
            word.strongs?.let { s ->
                db.core.list("SELECT $SENSE_COLUMNS FROM sense WHERE strongs = ? ORDER BY occurrences DESC", s.take(5), map = ::toSense)
            }.orEmpty()
        }
        // Synonym discussions often sit under only one of the words; find one that mentions this word.
        val lemma = here.firstOrNull()?.lemma ?: others.firstOrNull()?.lemma
        // Also when this word's own note is only a pointer ("See the discussion … in the entry for ἀγαπάω").
        val ownNote = here.firstOrNull()?.comment
        val related = if (lemma != null && (ownNote == null || ownNote.startsWith("See "))) {
            db.core.list(
                "SELECT $SENSE_COLUMNS FROM sense WHERE comment LIKE ? AND lemma <> ? ORDER BY occurrences DESC LIMIT 1",
                "%$lemma%", lemma, map = ::toSense,
            ).firstOrNull()
        } else {
            null
        }
        val translations = senseTranslations(lang, (here + others + listOfNotNull(related)).map { it.id })
        fun Sense.translated() = copy(translation = translations[id])
        WordDetails(
            word, lexicon, parsing, occurrences,
            here.map { it.translated() }, others.map { it.translated() }, related?.translated(),
        )
    }

    private fun senseTranslations(lang: String, ids: List<Int>): Map<Int, SenseTranslation> {
        val pack = if (lang != "en" && ids.isNotEmpty()) db.pack(lang) else null
        return pack?.list(
            "SELECT sense_id, definition, glosses, comment, domain, source, translator FROM sense_text " +
                "WHERE sense_id IN (${ids.joinToString()})",
        ) { c ->
            c.getInt(0) to SenseTranslation(
                c.stringOrNull(1), c.stringOrNull(2), c.stringOrNull(3), c.stringOrNull(4), c.getString(5),
                c.stringOrNull(6),
            )
        }?.toMap().orEmpty()
    }

    /**
     * Searches by Strong's number ("H430", "G3056"), by original-language
     * lemma, or otherwise by words in the selected Bible (or the BSB for Latin-script
     * queries when a Bible in another script is selected).
     */
    suspend fun search(
        query: String,
        settings: Settings,
        /** Only verses from these books: 1..39 for the Old Testament, 40..66 for the New. */
        books: IntRange = 1..66,
        limit: Int = 500,
        /** The app's language, for verses that the chosen Bible does not have. */
        lang: String = "en",
    ): List<SearchHit> = withContext(Dispatchers.IO) {
        // Verse ids are BBCCCVVV, so a run of books is a range of ids.
        val within = "BETWEEN ${books.first * 1_000_000} AND ${books.last * 1_000_000 + 999_999}"
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()
        val strongs = STRONGS.matchEntire(q)
        when {
            strongs != null -> {
                val (prefix, digits, letter) = strongs.destructured
                val base = prefix.uppercase() + digits.toInt().toString().padStart(4, '0')
                val ids = if (letter.isNotEmpty()) {
                    verseIdsWhere("strongs = ? AND verse_id $within", limit, base + letter.uppercase())
                } else {
                    verseIdsWhere("strongs >= ? AND strongs < ? AND verse_id $within", limit, base, nextKey(base))
                }
                hitsFor(ids, settings.verseText, lang)
            }
            q.any { it in '֐'..'׿' || it in 'Ͱ'..'Ͽ' || it in 'ἀ'..'῿' } -> {
                val keys = db.core.list(
                    "SELECT strongs FROM lexicon WHERE lemma LIKE ? ESCAPE '\\' LIMIT 50",
                    "%" + escapeLike(Normalizer.normalize(q, Normalizer.Form.NFC)) + "%",
                ) { it.getString(0) }
                if (keys.isEmpty()) {
                    emptyList()
                } else {
                    val marks = keys.joinToString(",") { "?" }
                    hitsFor(verseIdsWhere("strongs IN ($marks) AND verse_id $within", limit, *keys.toTypedArray()), settings.verseText, lang)
                }
            }
            else -> {
                val like = "%" + escapeLike(q) + "%"
                // A query in the selected Bible's letters searches that Bible (KJV, the
                // Telugu IRV, the Reina-Valera…). When it finds nothing there, or the letters
                // are others, it may be English: then it searches the BSB.
                val letters = scriptOf(q)
                val selected = if (settings.verseText == "en") null else textDb(settings.verseText)?.takeIf { letters == null || letters == scriptIn(it) }
                val own = selected?.list("SELECT verse_id, text FROM verse_text WHERE text LIKE ? ESCAPE '\\' AND verse_id $within ORDER BY verse_id LIMIT $limit", like) {
                    SearchHit(it.getInt(0), it.getString(1))
                }.orEmpty()
                if (own.isNotEmpty() || settings.verseLang == "en" && selected != null) {
                    own
                } else {
                    db.core.list("SELECT id, text_en FROM verse WHERE text_en LIKE ? ESCAPE '\\' AND id $within ORDER BY id LIMIT $limit", like) {
                        SearchHit(it.getInt(0), it.getString(1))
                    }
                }
            }
        }
    }

    suspend fun sources(): List<SourceInfo> = withContext(Dispatchers.IO) {
        db.core.list("SELECT name, license, url, usage FROM source") {
            SourceInfo(it.getString(0), it.getString(1), it.getString(2), it.getString(3))
        }
    }

    suspend fun packs(): List<PackInfo> = withContext(Dispatchers.IO) {
        db.packLanguages.mapNotNull { lang ->
            val pack = db.pack(lang) ?: return@mapNotNull null
            val meta = pack.list("SELECT key, value FROM meta") { it.getString(0) to it.getString(1) }.toMap()
            PackInfo(
                lang = lang,
                name = meta["name"] ?: lang,
                translation = meta["translation"].orEmpty(),
                license = meta["license"].orEmpty(),
                copyright = meta["copyright"].orEmpty(),
                url = meta["url"].orEmpty(),
                hasVerses = pack.list("SELECT EXISTS (SELECT 1 FROM verse_text)") { it.getInt(0) == 1 }.first(),
                hasGlosses = pack.list("SELECT EXISTS (SELECT 1 FROM word_gloss)") { it.getInt(0) == 1 }.first(),
                hasMeanings = pack.list("SELECT EXISTS (SELECT 1 FROM sense_text)") { it.getInt(0) == 1 }.first(),
            )
        }
    }

    /**
     * Every complete Bible the reader can choose, grouped by language (English first, then
     * the app's languages in their usual order): the BSB, each pack's text, the extra Bibles.
     */
    suspend fun verseTextOptions(): List<VerseTextInfo> = withContext(Dispatchers.IO) {
        fun meta(d: SQLiteDatabase) = d.list("SELECT key, value FROM meta") { it.getString(0) to it.getString(1) }.toMap()
        val bsb = VerseTextInfo("en", "en", "BSB", BSB_NAME, "Public Domain", "", "https://berean.bible")
        val packTexts = db.packLanguages.mapNotNull { lang ->
            val pack = db.pack(lang) ?: return@mapNotNull null
            if (pack.list("SELECT EXISTS (SELECT 1 FROM verse_text)") { it.getInt(0) == 1 }.first() != true) return@mapNotNull null
            val m = meta(pack)
            VerseTextInfo(lang, lang, m["short"] ?: m["abbr"] ?: lang, m["translation"].orEmpty(), m["license"].orEmpty(),
                m["copyright"].orEmpty(), m["url"].orEmpty())
        }
        val extra = db.textKeys.map { key ->
            val m = db.textMeta(key)
            VerseTextInfo(key, m["lang"] ?: key.substringBefore('-'), m["short"] ?: key, m["translation"].orEmpty(),
                m["license"].orEmpty(), m["copyright"].orEmpty(), m["url"].orEmpty())
        }
        // The app's languages, then the others as the list of downloads has them.
        val order = (listOf("en") + AppLanguage.supported + AppLanguage.ofBibles.keys).distinct()
        (listOf(bsb) + packTexts + extra).sortedWith(
            compareBy<VerseTextInfo>({ order.indexOf(it.lang).let { i -> if (i < 0) Int.MAX_VALUE else i } }, { it.key.contains('-') }),
        )
    }

    /** The words of a short passage in the Bible [textKey]; empty where that Bible does not have it. */
    suspend fun passage(ref: IntroRef, textKey: String): String = withContext(Dispatchers.IO) {
        withoutLoneMarks(verseTexts(textKey, ref.verseId, ref.end).toSortedMap().values.joinToString(" "))
    }

    /** Text of the given verses in the Bible that [textFor] names (for the Saved list), in the order given. */
    suspend fun verses(ids: List<Int>, textKey: String, lang: String): List<SearchHit> = withContext(Dispatchers.IO) { hitsFor(ids, textKey, lang) }

    /**
     * The Bible that [book] is read in when [key] is chosen: [key] itself or, where it has only a part
     * of the Bible, the one in the app's language [lang], and at last the BSB.
     */
    suspend fun textFor(key: String, book: Int, lang: String): String = withContext(Dispatchers.IO) { textOf(key, book, lang) }

    private fun textOf(key: String, book: Int, lang: String): String {
        val verses = "BETWEEN ${book * 1_000_000} AND ${book * 1_000_000 + 999_999}"
        return listOf(key, lang).firstOrNull { k ->
            k == "en" || textDb(k)?.list("SELECT EXISTS (SELECT 1 FROM verse_text WHERE verse_id $verses)") { it.getInt(0) == 1 }?.first() == true
        } ?: "en"
    }

    /** The letters that the Bible in [db] is written in. */
    private fun scriptIn(db: SQLiteDatabase): Character.UnicodeScript? =
        db.list("SELECT text FROM verse_text LIMIT 1") { it.getString(0) }.firstOrNull()?.let(::scriptOf)

    /**
     * Verses linked to [verseId] (OpenBible.info), the most helpful first, with their text in
     * [lang] and their references in [bookLang] (the app's language, like the reader's title).
     */
    suspend fun crossReferences(verseId: Int, textKey: String, bookLang: String): List<CrossRef> = withContext(Dispatchers.IO) {
        val links = db.core.list("SELECT to_start, to_end FROM xref WHERE verse_id = $verseId ORDER BY votes DESC") {
            it.getInt(0) to it.getInt(1)
        }
        if (links.isEmpty()) return@withContext emptyList()
        val books = books(bookLang)
        val texts = HashMap<Int, String>()
        links.flatMap { listOf(it.first / 1000, it.second / 1000) }.distinct().forEach { k ->
            texts.putAll(verseTexts(textOf(textKey, k / 1000, bookLang), k * 1000, k * 1000 + 999))
        }
        links.map { (start, end) ->
            // A range is shown by its first verses; the reader opens at the start.
            val text = texts.filterKeys { it in start..end }.toSortedMap().values.take(3).joinToString(" ")
            CrossRef(start, end, rangeLabel(start, end, books), text)
        }
    }

    /** How many cross-references each verse of a chapter has, for the link marks in the reader. */
    suspend fun crossRefCounts(book: Int, chapter: Int): Map<Int, Int> = withContext(Dispatchers.IO) {
        val lo = Ref.id(book, chapter, 0)
        val hi = Ref.id(book, chapter, 999)
        db.core.list("SELECT verse_id, COUNT(*) FROM xref WHERE verse_id BETWEEN $lo AND $hi GROUP BY verse_id") {
            it.getInt(0) to it.getInt(1)
        }.toMap()
    }

    private fun rangeLabel(start: Int, end: Int, books: List<Book>): String {
        fun name(id: Int) = books.getOrNull(Ref.book(id) - 1)?.name ?: "?"
        val from = "${name(start)} ${Ref.chapter(start)}:${Ref.verse(start)}"
        return when {
            end == start -> from
            Ref.book(end) != Ref.book(start) -> "$from – ${name(end)} ${Ref.chapter(end)}:${Ref.verse(end)}"
            Ref.chapter(end) != Ref.chapter(start) -> "$from–${Ref.chapter(end)}:${Ref.verse(end)}"
            else -> "$from–${Ref.verse(end)}"
        }
    }

    private fun glossOverrides(lang: String, fromId: Long, toId: Long): Map<Long, String> =
        db.pack(lang)?.list("SELECT word_id, gloss FROM word_gloss WHERE word_id BETWEEN $fromId AND $toId") {
            it.getLong(0) to it.getString(1)
        }?.toMap().orEmpty()

    /** The database holding the verse text of Bible [key]; null for the BSB, which is in the core. */
    private fun textDb(key: String): SQLiteDatabase? = db.pack(key) ?: db.text(key)

    private fun verseTexts(key: String, lo: Int, hi: Int): Map<Int, String> {
        val pack = if (key != "en") textDb(key) else null
        val rows = pack?.list("SELECT verse_id, text FROM verse_text WHERE verse_id BETWEEN $lo AND $hi") {
            it.getInt(0) to it.getString(1)
        } ?: db.core.list("SELECT id, text_en FROM verse WHERE id BETWEEN $lo AND $hi AND text_en IS NOT NULL") {
            it.getInt(0) to it.getString(1)
        }
        return rows.toMap()
    }

    private fun verseIdsWhere(condition: String, limit: Int, vararg args: String): List<Int> =
        db.core.list(
            """SELECT DISTINCT (SELECT v.verse_id FROM verse_words v WHERE v.first <= word.id ORDER BY v.first DESC LIMIT 1) AS verse
               FROM word WHERE $condition ORDER BY verse LIMIT $limit""", *args,
        ) {
            it.getInt(0)
        }

    private fun hitsFor(ids: List<Int>, textKey: String, lang: String): List<SearchHit> {
        if (ids.isEmpty()) return emptyList()
        val texts = HashMap<Int, String>()
        // Verse ids of one search are usually spread out; fetch per chapter range.
        ids.groupBy { it / 1000 }.forEach { (chapterKey, _) ->
            texts.putAll(verseTexts(textOf(textKey, chapterKey / 1000, lang), chapterKey * 1000, chapterKey * 1000 + 999))
        }
        return ids.map { SearchHit(it, texts[it].orEmpty()) }
    }

    /** A book's introduction in [lang], falling back to English field by field. */
    suspend fun intro(bookId: Int, lang: String): BookIntro? = withContext(Dispatchers.IO) {
        val row = db.core.list("SELECT facts, text FROM intro WHERE book_id = ?", bookId.toString()) {
            org.json.JSONObject(it.getString(0)) to org.json.JSONObject(it.getString(1))
        }.firstOrNull() ?: return@withContext null
        val (facts, english) = row
        val pack = if (lang == "en") null else db.pack(lang)
        // A pack without introductions has no intro tables; treat that like a missing row.
        fun <T> fromPack(block: (SQLiteDatabase) -> T): T? = pack?.let { p -> runCatching { block(p) }.getOrNull() }

        val translated = fromPack { p ->
            p.list("SELECT text, source FROM intro WHERE book_id = ?", bookId.toString()) {
                org.json.JSONObject(it.getString(0)) to it.getString(1)
            }.firstOrNull()
        }
        val text = translated?.first
        fun field(name: String) = text?.optString(name)?.takeIf { it.isNotBlank() } ?: english.optString(name)
        fun list(o: org.json.JSONObject?, name: String) = o?.optJSONArray(name)?.let { a -> List(a.length()) { a.getString(it) } }

        val placeNames = fromPack { p -> p.list("SELECT key, name FROM intro_place") { it.getString(0) to it.getString(1) }.toMap() }.orEmpty()
        val places = db.core.list("SELECT key, lat, lon, name FROM intro_place") {
            val key = it.getString(0)
            key to IntroPlace(key, placeNames[key] ?: it.getString(3), it.getDouble(1), it.getDouble(2))
        }.toMap()

        val findKeys = list(facts, "finds").orEmpty()
        val findText = fromPack { p ->
            p.list("SELECT key, name, date, kept, note FROM intro_find") { c ->
                c.getString(0) to listOf(c.stringOrNull(1), c.stringOrNull(2), c.stringOrNull(3), c.stringOrNull(4))
            }.toMap()
        }.orEmpty()
        val finds = findKeys.mapNotNull { key ->
            db.core.list("SELECT site, name, date, kept, note FROM intro_find WHERE key = ?", key) { c ->
                val t = findText[key]
                IntroFind(
                    key, t?.get(0) ?: c.getString(1), t?.get(1) ?: c.getString(2), t?.get(2) ?: c.getString(3),
                    t?.get(3) ?: c.getString(4), places.getValue(c.getString(0)),
                )
            }.firstOrNull()
        }

        // One marker per place, with every reason it is on this map.
        val roles = LinkedHashMap<String, MutableSet<PlaceRole>>()
        facts.optJSONArray("places")?.let { a ->
            for (i in 0 until a.length()) {
                val entry = a.getJSONArray(i)
                val role = if (entry.getString(1) == "written") PlaceRole.WRITTEN else PlaceRole.SETTING
                roles.getOrPut(entry.getString(0)) { mutableSetOf() } += role
            }
        }
        for (f in finds) roles.getOrPut(f.site.key) { mutableSetOf() } += PlaceRole.FIND
        val markers = roles.mapNotNull { (key, r) -> places[key]?.let { MapMarker(it, r) } }

        val genreKey = "genre." + facts.optString("genre")
        val genre = fromPack { p -> p.list("SELECT value FROM intro_label WHERE key = ?", genreKey) { it.getString(0) }.firstOrNull() }
            ?: db.core.list("SELECT value FROM intro_label WHERE key = ?", genreKey) { it.getString(0) }.firstOrNull().orEmpty()

        val verses = list(facts, "verses").orEmpty().map { v ->
            val (chapter, verse) = v.substringBefore('-').split(':').map(String::toInt)
            IntroVerse(v, Ref.id(bookId, chapter, verse))
        }

        // Daily life: titles and texts may be translated; references and guide links come from English.
        val bookNames = books(lang)
        val englishLife = english.optJSONArray("life")
        val translatedLife = text?.optJSONArray("life")?.takeIf { it.length() == englishLife?.length() }
        val life = englishLife?.let { a ->
            List(a.length()) { n ->
                val en = a.getJSONObject(n)
                val tr = translatedLife?.optJSONObject(n)
                LifeTopic(
                    title = tr?.optString("title")?.takeIf { it.isNotBlank() } ?: en.optString("title"),
                    text = tr?.optString("text")?.takeIf { it.isNotBlank() } ?: en.optString("text"),
                    refs = introRefs(en, bookNames),
                    guide = en.optString("guide").takeIf { it.isNotBlank() },
                )
            }
        }.orEmpty()

        val (eras, eraNote) = eras(lang)
        val timeline = facts.optJSONObject("when")?.let { w ->
            fun range(name: String) = w.optJSONArray(name)?.let { a -> eraIndex(eras, a.getString(0))..eraIndex(eras, a.getString(1)) }
            range("events")?.let { BookTimeline(eras, it, eraNote) }
        }

        BookIntro(
            bookId = bookId,
            original = facts.optString("original"),
            translit = facts.optString("translit"),
            meaning = field("meaning"),
            genre = genre,
            author = field("author"),
            date = field("date"),
            written = field("written"),
            audience = field("audience"),
            summary = field("summary"),
            purpose = field("purpose"),
            history = field("history"),
            themes = list(text, "themes") ?: list(english, "themes").orEmpty(),
            verses = verses,
            markers = markers,
            finds = finds,
            world = field("world"),
            life = life,
            timeline = timeline,
            inEnglish = lang != "en" && text == null,
            translation = translated?.second,
        )
    }

    private fun eraIndex(eras: List<Era>, key: String) = eras.indexOfFirst { it.key == key }.coerceAtLeast(0)

    /** The references of a daily-life topic or guide section ("book.chapter[.verse[-end]]"), labelled in the reader's language. */
    private fun introRefs(o: org.json.JSONObject, books: List<Book>): List<IntroRef> =
        o.optJSONArray("refs")?.let { refLabels(it, books) }.orEmpty()

    /** References "book.chapter[.verse[-end]]", labelled with the [books]' names. */
    fun refLabels(a: org.json.JSONArray, books: List<Book>): List<IntroRef> =
        List(a.length()) { a.getString(it) }.mapNotNull { norm ->
            val end = norm.substringAfter('-', "").toIntOrNull()
            val parts = norm.substringBefore('-').split('.').map { it.toIntOrNull() ?: return@mapNotNull null }
            val book = books.getOrNull(parts[0] - 1) ?: return@mapNotNull null
            val chapter = parts.getOrNull(1) ?: return@mapNotNull null
            val verse = parts.getOrNull(2)
            val label = buildString {
                append(book.name).append(' ').append(chapter)
                if (verse != null) append(':').append(verse)
                if (end != null) append('–').append(end)
            }
            IntroRef(label, Ref.id(book.id, chapter, verse ?: 1), Ref.id(book.id, chapter, end ?: verse ?: 1))
        }

    /** A label from the language pack's intro_label table, or the English one. */
    private fun introLabel(key: String, lang: String): String? {
        val pack = if (lang == "en") null else db.pack(lang)
        val sql = "SELECT value FROM intro_label WHERE key = ?"
        return pack?.let { p -> runCatching { p.list(sql, key) { it.getString(0) }.firstOrNull() }.getOrNull() }
            ?: db.core.list(sql, key) { it.getString(0) }.firstOrNull()
    }

    private val eraCache = java.util.concurrent.ConcurrentHashMap<String, Pair<List<Era>, String>>()

    /** The periods of Bible history in order, in [lang] where translated, and the note about dates. */
    suspend fun eras(lang: String): Pair<List<Era>, String> = eraCache[lang] ?: withContext(Dispatchers.IO) {
        val pack = if (lang == "en") null else db.pack(lang)
        val translated = pack?.let { p ->
            runCatching {
                p.list("SELECT key, name, dates, summary, powers FROM era") { c ->
                    c.getString(0) to List(4) { c.stringOrNull(it + 1) }
                }.toMap()
            }.getOrNull()
        }.orEmpty()
        val eras = db.core.list("SELECT key, name, dates, summary, powers FROM era ORDER BY ord") { c ->
            val t = translated[c.getString(0)]
            Era(
                c.getString(0),
                t?.get(0) ?: c.getString(1),
                t?.get(1) ?: c.getString(2),
                t?.get(2) ?: c.getString(3),
                t?.get(3) ?: c.getString(4),
            )
        }
        (eras to introLabel("era.note", lang).orEmpty()).also { eraCache[lang] = it }
    }

    /**
     * The whole-Bible timeline: each era with the books whose story falls in it. A book's "overview"
     * eras, if given, place books that span many eras or tell no story (Psalms, Proverbs…).
     */
    suspend fun timeline(lang: String): Pair<List<TimelineEra>, String> = withContext(Dispatchers.IO) {
        val (eras, note) = eras(lang)
        val books = books(lang)
        val byEra = List(eras.size) { mutableListOf<Book>() }
        db.core.list("SELECT book_id, facts FROM intro ORDER BY book_id") { it.getInt(0) to org.json.JSONObject(it.getString(1)) }
            .forEach { (id, facts) ->
                val w = facts.optJSONObject("when") ?: return@forEach
                val book = books.getOrNull(id - 1) ?: return@forEach
                val overview = w.optJSONArray("overview")
                if (overview != null) {
                    for (i in 0 until overview.length()) byEra[eraIndex(eras, overview.getString(i))] += book
                } else {
                    val a = w.optJSONArray("events") ?: return@forEach
                    for (i in eraIndex(eras, a.getString(0))..eraIndex(eras, a.getString(1))) byEra[i] += book
                }
            }
        eras.mapIndexed { i, e -> TimelineEra(e, byEra[i]) } to note
    }

    /**
     * All "Life in Bible times" articles in [lang], falling back to English per article;
     * with [family], the articles about Adam and Eve's family ("family-…") instead.
     */
    suspend fun guide(lang: String, family: Boolean = false): List<GuideArticle> = withContext(Dispatchers.IO) {
        val bookNames = books(lang)
        val pack = if (lang == "en") null else db.pack(lang)
        val translated = pack?.let { p ->
            runCatching { p.list("SELECT key, text FROM guide") { it.getString(0) to org.json.JSONObject(it.getString(1)) }.toMap() }.getOrNull()
        }.orEmpty()
        db.core.list("SELECT key, text FROM guide WHERE key ${if (family) "" else "NOT "}LIKE 'family-%' ORDER BY ord") {
            it.getString(0) to org.json.JSONObject(it.getString(1))
        }
            .map { (key, en) ->
                val enSections = en.getJSONArray("sections")
                val tr = translated[key]?.takeIf { it.optJSONArray("sections")?.length() == enSections.length() }
                val trSections = tr?.getJSONArray("sections")
                GuideArticle(
                    key = key,
                    title = tr?.optString("title")?.takeIf { it.isNotBlank() } ?: en.getString("title"),
                    summary = tr?.optString("summary")?.takeIf { it.isNotBlank() } ?: en.getString("summary"),
                    sections = List(enSections.length()) { n ->
                        val e = enSections.getJSONObject(n)
                        val t = trSections?.optJSONObject(n)
                        GuideSection(
                            t?.optString("title")?.takeIf { it.isNotBlank() } ?: e.getString("title"),
                            t?.optString("text")?.takeIf { it.isNotBlank() } ?: e.getString("text"),
                            introRefs(e, bookNames),
                        )
                    },
                    inEnglish = lang != "en" && tr == null,
                    translation = if (tr != null) "machine" else null,
                )
            }
    }

    @Volatile private var world: MapWorld? = null

    /** Coastlines, lakes, rivers and today's borders for the maps (loaded once). */
    suspend fun mapWorld(): MapWorld = world ?: withContext(Dispatchers.IO) {
        MapWorld(
            db.core.list("SELECT kind, data FROM map_shape ORDER BY id") { c ->
                val bytes = java.nio.ByteBuffer.wrap(c.getBlob(1)).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                MapShape(c.getString(0), FloatArray(bytes.remaining()) { bytes.get(it) / 100f })
            },
        ).also { world = it }
    }

    private val atlasCache = java.util.concurrent.ConcurrentHashMap<String, Atlas>()

    /** The maps of the eras, in [lang] where translated and otherwise in English. */
    suspend fun atlas(lang: String): Atlas = atlasCache[lang] ?: withContext(Dispatchers.IO) {
        fun texts(d: SQLiteDatabase) = d.list("SELECT key, text FROM atlas_text") { it.getString(0) to org.json.JSONObject(it.getString(1)) }.toMap()
        val en = texts(db.core)
        val pack = if (lang == "en") null else db.pack(lang)
        val local = pack?.let { runCatching { texts(it) }.getOrNull() }.orEmpty()
        val books = books(lang)

        /** A name, or with [field] one text of an entry. */
        fun text(section: String, key: String, field: String? = null): String? {
            for (t in listOf(local[section], en[section])) {
                val v = if (field == null) t?.optString(key) else t?.optJSONObject(key)?.optString(field)
                if (!v.isNullOrBlank()) return v
            }
            return null
        }
        // Many places are already named on the book maps.
        fun names(d: SQLiteDatabase) = d.list("SELECT key, name FROM intro_place") { it.getString(0) to it.getString(1) }.toMap()
        fun Map<String, org.json.JSONObject>.name(key: String) =
            get("places")?.optJSONObject(key)?.optString("name")?.takeIf { it.isNotBlank() }
        val localNames = pack?.let { runCatching { names(it) }.getOrNull() }.orEmpty()
        val enNames = names(db.core)

        val places = db.core.list("SELECT key, lat, lon, country, refs FROM atlas_place") { c ->
            val key = c.getString(0)
            AtlasPlace(
                key, local.name(key) ?: localNames[key] ?: en.name(key) ?: enNames[key] ?: key,
                c.getDouble(1), c.getDouble(2), text("places", key, "today").orEmpty(), c.stringOrNull(3), text("places", key, "note"),
                refLabels(org.json.JSONArray(c.getString(4)), books), text("names", key, "mean"), text("names", key, "story"),
            )
        }.associateBy { it.key }

        fun org.json.JSONArray.floats() = FloatArray(length()) { getDouble(it).toFloat() }
        fun org.json.JSONArray.pairs() = FloatArray(length() * 2) { getJSONArray(it / 2).getDouble(it % 2).toFloat() }
        fun <T> org.json.JSONArray.each(f: (org.json.JSONArray) -> T) = List(length()) { f(getJSONArray(it)) }
        fun <T> org.json.JSONArray.eachObject(f: (org.json.JSONObject) -> T) = List(length()) { f(getJSONObject(it)) }
        val eras = eras(lang).first.associateBy { it.key }
        val maps = db.core.list("SELECT key, data FROM atlas_era") { it.getString(0) to org.json.JSONObject(it.getString(1)) }.toMap()
        Atlas(
            maps = eras.values.mapNotNull { era ->
                val d = maps[era.key] ?: return@mapNotNull null
                val v = d.getJSONArray("view")
                AtlasMap(
                    era, text("eras", era.key, "when").orEmpty(), text("eras", era.key, "caption").orEmpty(),
                    MapBox.of(v.getDouble(0), v.getDouble(1), v.getDouble(2), v.getDouble(3)),
                    powers = d.getJSONArray("powers").eachObject { p ->
                        val at = p.getJSONArray("at").floats()
                        AtlasPower(
                            text("powers", p.getString("key")).orEmpty(), p.getString("tone"), at[0], Mercator.y(at[1].toDouble()),
                            p.getJSONArray("rings").each { MapLine.rounded(it.pairs()) },
                        )
                    },
                    peoples = d.getJSONArray("peoples").each { p ->
                        AtlasPeople(text("peoples", p.getString(0)).orEmpty(), p.getString(1), p.getDouble(2).toFloat(), Mercator.y(p.getDouble(3)))
                    },
                    spots = d.getJSONArray("places").each { p -> places[p.getString(0)]?.let { AtlasSpot(it, p.length() > 1) } }.filterNotNull(),
                    landmarks = d.optJSONArray("landmarks")?.each { p ->
                        val kind = when (p.optString(1)) { "mountain" -> AtlasLandmark.Kind.MOUNTAIN; "water" -> AtlasLandmark.Kind.WATER; else -> AtlasLandmark.Kind.OTHER }
                        places[p.getString(0)]?.let { AtlasLandmark(it, kind, p.length() > 2) }
                    }.orEmpty().filterNotNull(),
                    routes = d.getJSONArray("routes").eachObject { r ->
                        val key = r.getString("key")
                        val way = Way(MapLine.of(r.getJSONArray("line").pairs()), r.getJSONArray("sea").each { it.getInt(0)..it.getInt(1) })
                        val steps = r.getJSONArray("steps")
                        // A language pack of another version may tell of fewer stops: then in English.
                        val told = listOf(local["steps"], en["steps"]).firstNotNullOf { t -> t?.optJSONArray(key)?.takeIf { it.length() == steps.length() } }
                        AtlasRoute(key, text("routes", key).orEmpty(), r.getInt("tone"), way, r.getInt("km"), List(steps.length()) { i ->
                            val s = steps.getJSONArray(i)
                            val t = told.getJSONObject(i)
                            val place = if (s.isNull(1)) null else places[s.getString(1)]
                            val at = way.at(s.getInt(0))
                            AtlasStep(
                                place?.name ?: t.optString("name"), t.getString("text"), place, at, s.getInt(2),
                                refLabels(s.getJSONArray(3), books), way.x(at), way.y(at),
                            )
                        }, text("about", key), r.has("hidden"), r.optString("group").ifEmpty { null })
                    },
                    elsewhere = d.getJSONArray("elsewhere").each { e ->
                        val key = e.getString(0)
                        AtlasEvent(key, text("elsewhere", key, "name").orEmpty(), text("elsewhere", key, "note").orEmpty(),
                            e.getDouble(1).toFloat(), Mercator.y(e.getDouble(2)))
                    },
                )
            },
            places = places,
            countries = db.core.list("SELECT code, lon, lat, rank FROM country ORDER BY rank") { c ->
                Country(c.getString(0), c.getFloat(1), Mercator.y(c.getDouble(2)), c.getFloat(3))
            },
            inEnglish = lang != "en" && local.isEmpty(),
            translation = if (local.isEmpty()) null else "machine",
        ).also { atlasCache[lang] = it }
    }

    private companion object {
        const val SENSE_COLUMNS = "id, entry, lemma, domain, definition, glosses, comment, occurrences"

        fun toSense(c: Cursor) = Sense(
            id = c.getInt(0), entry = c.getString(1), lemma = c.getString(2), domain = c.stringOrNull(3),
            definition = c.stringOrNull(4), glosses = c.stringOrNull(5), comment = c.stringOrNull(6),
            occurrences = c.getInt(7),
        )

        val STRONGS = Regex("""([HhGg])\s*0*(\d{1,4})([A-Za-z]?)""")

        fun nextKey(base: String) = base.take(1) + (base.drop(1).toInt() + 1).toString().padStart(4, '0')

        fun escapeLike(s: String) = s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
    }
}

internal inline fun <T> SQLiteDatabase.list(sql: String, vararg args: String, map: (Cursor) -> T): List<T> =
    rawQuery(sql, args).use { c ->
        buildList(c.count) { while (c.moveToNext()) add(map(c)) }
    }

internal fun Cursor.stringOrNull(index: Int): String? = if (isNull(index)) null else getString(index)

/**
 * [text] without an opening quotation mark at its start whose closing one stands in a later verse, or a closing
 * one at its end that was opened before: a verse shown by itself. The words stay as they are.
 */
internal fun withoutLoneMarks(text: String): String {
    var t = text.trim()
    for ((open, close) in listOf('“' to '”', '«' to '»')) {
        if (t.startsWith(open) && t.count { it == open } > t.count { it == close }) t = t.drop(1).trimStart()
        if (t.endsWith(close) && t.count { it == close } > t.count { it == open }) t = t.dropLast(1).trimEnd()
    }
    return t
}

/** The letters that [text] is written in (Latin, Devanagari, Arabic…), by its first one; null where it has none. */
internal fun scriptOf(text: String): Character.UnicodeScript? =
    text.firstOrNull { it.isLetter() }?.let { Character.UnicodeScript.of(it.code) }
