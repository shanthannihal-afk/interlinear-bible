package org.openinterlinear.bible.data

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.text.Normalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.openinterlinear.bible.text.Display

class BibleRepository(private val db: BibleDatabase) {

    private val bookCache = java.util.concurrent.ConcurrentHashMap<String, List<Book>>()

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
            """SELECT id, verse_id, lang, text, translit, gloss, strongs, morph, editions, type, note, pron, sense, sense2
               FROM word
               WHERE verse_id BETWEEN $lo AND $hi AND text <> ''
                 AND (editions IS NULL OR (editions & ${settings.ntText.mask}) <> 0)
               ORDER BY verse_id, pos"""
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
                hitsFor(ids, settings.verseText)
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
                    hitsFor(verseIdsWhere("strongs IN ($marks) AND verse_id $within", limit, *keys.toTypedArray()), settings.verseText)
                }
            }
            else -> {
                val like = "%" + escapeLike(q) + "%"
                // A query in the selected Bible's script searches that Bible (KJV, the
                // Telugu IRV…); otherwise Latin-script queries search the BSB, as when
                // Spanish or Telugu is selected and the query is in English.
                val latin = q.all { it.code < 0x250 }
                val selected = if (latin == (settings.verseLang == "en")) textDb(settings.verseText) else null
                if (selected != null) {
                    selected.list("SELECT verse_id, text FROM verse_text WHERE text LIKE ? ESCAPE '\\' AND verse_id $within ORDER BY verse_id LIMIT $limit", like) {
                        SearchHit(it.getInt(0), it.getString(1))
                    }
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
        val order = listOf("en") + org.openinterlinear.bible.AppLanguage.supported.filter { it != "en" }
        (listOf(bsb) + packTexts + extra).sortedWith(
            compareBy<VerseTextInfo>({ order.indexOf(it.lang).let { i -> if (i < 0) Int.MAX_VALUE else i } }, { it.key.contains('-') }),
        )
    }

    /** Text of the given verses in the Bible [textKey] (for the Saved list), in the order given. */
    suspend fun verses(ids: List<Int>, textKey: String): List<SearchHit> = withContext(Dispatchers.IO) { hitsFor(ids, textKey) }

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
            texts.putAll(verseTexts(textKey, k * 1000, k * 1000 + 999))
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
        db.core.list("SELECT DISTINCT verse_id FROM word WHERE $condition ORDER BY verse_id LIMIT $limit", *args) {
            it.getInt(0)
        }

    private fun hitsFor(ids: List<Int>, textKey: String): List<SearchHit> {
        if (ids.isEmpty()) return emptyList()
        val texts = HashMap<Int, String>()
        // Verse ids of one search are usually spread out; fetch per chapter range.
        ids.groupBy { it / 1000 }.forEach { (chapterKey, _) ->
            texts.putAll(verseTexts(textKey, chapterKey * 1000, chapterKey * 1000 + 999))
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
            inEnglish = lang != "en" && text == null,
            translation = translated?.second,
        )
    }

    @Volatile private var shapes: List<MapShape>? = null

    /** Coastlines, lakes and rivers for the book maps (loaded once). */
    suspend fun mapShapes(): List<MapShape> = shapes ?: withContext(Dispatchers.IO) {
        db.core.list("SELECT kind, data FROM map_shape ORDER BY id") { c ->
            val bytes = java.nio.ByteBuffer.wrap(c.getBlob(1)).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            MapShape(c.getString(0), FloatArray(bytes.remaining()) { bytes.get(it) / 100f })
        }.also { shapes = it }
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

private inline fun <T> SQLiteDatabase.list(sql: String, vararg args: String, map: (Cursor) -> T): List<T> =
    rawQuery(sql, args).use { c ->
        buildList(c.count) { while (c.moveToNext()) add(map(c)) }
    }

private fun Cursor.stringOrNull(index: Int): String? = if (isNull(index)) null else getString(index)
