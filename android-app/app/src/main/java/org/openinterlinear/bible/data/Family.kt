package org.openinterlinear.bible.data

import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Someone in Adam and Eve's family (STEPBible TIPNR). [x], [y] place descendants on the
 * family tree in columns and generations; people who married in, or whose line is not
 * recorded at all, have no place ([placed] false).
 */
data class Person(
    val id: Int,
    /** In the reader's language where its Bible names the person, else English. */
    val name: String,
    val englishName: String,
    /** Other names ("Abram"), comma-separated. */
    val aka: String?,
    /** 'm', 'f', or 'g' for a people or clan (the Jebusites). */
    val sex: Char,
    /** Known only as someone's wife, son or daughter; [name] then describes them in English. */
    val unnamed: Boolean,
    /** king, queen, priest, high_priest, levite, prophet, prophetess, judge, warrior, singer, apostle, giant, ruler. */
    val role: String?,
    /** Timeline era key (content/intro/eras.json). */
    val era: String?,
    /** Person id of the tribe's founder (Judah, Levi…). */
    val tribe: Int?,
    /** One line about them, in the reader's language where there is one, else in English. */
    val brief: String?,
    val briefInEnglish: Boolean,
    val verses: Int,
    val firstVerse: Int?,
    val parent: Int?,
    /** Flags of the line from [parent]: see [Kin]. */
    val link: Int,
    val x: Float,
    val y: Float,
    val placed: Boolean,
    /** Son of Noah the line comes from: 1 Shem, 2 Ham, 3 Japheth; 0 before the Flood. */
    val branch: Int,
    /** 1: on the line from Adam to Jesus; 2: in Matthew's genealogy; 4: in Luke's. */
    val line: Int,
    val lived: Int?,
    /** Age when the next person on the line from Adam was born. */
    val fatherAt: Int?,
    /** Year of birth counted from Adam (Hebrew text of Genesis). */
    val bornAm: Int?,
    /** u united kingdom, i Israel, j Judah, h Herod's family. */
    val kingdom: Char?,
    /** Reign, years BC negative. */
    val reignFrom: Int?,
    val reignTo: Int?,
    val reignApprox: Boolean,
    /** Key of a note on evidence outside the Bible. */
    val found: String?,
) {
    val onLine get() = (line and 1) != 0
    val king get() = kingdom != null
    /** The generation, counting Adam as the first. */
    val generation get() = y.toInt() + 1
}

/** A parent → child link. */
data class Kin(val parent: Int, val child: Int, val flags: Int) {
    val uncertain get() = (flags and UNCERTAIN) != 0
    val distant get() = (flags and DISTANT) != 0

    companion object {
        /** Only in Luke's list (Heli as Joseph's father, Cainan). */
        const val UNCERTAIN = 1
        /** Descended from, over generations that are not recorded. */
        const val DISTANT = 2
    }
}

data class Spouse(val a: Int, val b: Int, val flags: Int)

/** A family line (Adam to Noah, the kings of Judah…): people in order, the passages that give it. */
data class FamilyLine(
    val key: String,
    /** "path": each is the child of the one before; "list": in order of time. */
    val kind: String,
    val title: String,
    val note: String?,
    val people: List<Int>,
    val refs: List<IntroRef>,
)

/** Adam and Eve's family, everything the family screens need, in one language. */
class Family(
    val people: List<Person>,
    val kin: List<Kin>,
    val spouses: List<Spouse>,
    val lines: List<FamilyLine>,
    private val texts: Map<String, String>,
) {
    private val byId = people.associateBy { it.id }
    val childrenOf: Map<Int, List<Kin>> = kin.groupBy { it.parent }
    val parentsOf: Map<Int, List<Kin>> = kin.groupBy { it.child }
    private val spousesOf: Map<Int, List<Pair<Int, Int>>> =
        (spouses.map { it.a to (it.b to it.flags) } + spouses.map { it.b to (it.a to it.flags) }).groupBy({ it.first }, { it.second })

    operator fun get(id: Int): Person = byId.getValue(id)
    fun find(id: Int): Person? = byId[id]

    fun parents(id: Int) = parentsOf[id].orEmpty()
    fun children(id: Int) = childrenOf[id].orEmpty()
    fun spouses(id: Int): List<Pair<Person, Int>> = spousesOf[id].orEmpty().map { (other, flags) -> this[other] to flags }

    /** Other children of the same parents. */
    fun siblings(id: Int): List<Person> {
        val parents = parents(id).filter { !it.distant }.map { it.parent }.toSet()
        return parents.flatMap { children(it) }.filter { !it.distant }.map { it.child }.distinct().filter { it != id }.map { this[it] }
    }

    /** The people between Adam and [id] on the tree, Adam first. */
    fun ancestors(id: Int): List<Person> = generateSequence(this[id].parent) { find(it)?.parent }.map { this[it] }.toList().reversed()

    fun lineText(key: String): String? = texts["line.$key.title"]
    fun foundNote(key: String): String? = texts["found.$key"]

    /** People whose name (in the reader's language or English) starts a word with [query]. */
    fun search(query: String): List<Person> {
        val q = fold(query.trim())
        if (q.isEmpty()) return emptyList()
        return people.asSequence()
            .filter { !it.unnamed }
            .mapNotNull { p ->
                val names = listOf(p.name, p.englishName) + p.aka.orEmpty().split(", ")
                val rank = names.minOfOrNull { n ->
                    val f = fold(n)
                    when {
                        f == q -> 0
                        f.startsWith(q) -> 1
                        f.contains(q) -> 2
                        else -> 9
                    }
                } ?: 9
                if (rank < 9) p to rank else null
            }
            .sortedWith(compareBy<Pair<Person, Int>> { it.second }.thenByDescending { it.first.verses })
            .map { it.first }
            .take(40)
            .toList()
    }

    private fun fold(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
}

/** Reads the family from the core database and, for names and texts, the reader's language pack. */
class FamilyRepository(private val db: BibleDatabase, private val bible: BibleRepository) {
    private val cache = ConcurrentHashMap<String, Family>()

    /** Names in [lang] were downloaded or removed: read them again. */
    fun forget(lang: String) {
        cache.remove(lang)
    }

    suspend fun family(lang: String): Family = cache[lang] ?: withContext(Dispatchers.IO) {
        val pack = if (lang == "en") null else db.pack(lang)
        fun <T> fromPack(block: (android.database.sqlite.SQLiteDatabase) -> T): T? = pack?.let { p -> runCatching { block(p) }.getOrNull() }
        val local = fromPack { p -> p.list("SELECT id, name, aka FROM person_name") { it.getInt(0) to (it.getString(1) to it.stringOrNull(2)) }.toMap() }.orEmpty()
        val briefs = fromPack { p -> p.list("SELECT id, brief FROM person_brief") { it.getInt(0) to it.getString(1) }.toMap() }.orEmpty()
        val texts = db.core.list("SELECT key, text FROM family_text") { it.getString(0) to it.getString(1) }.toMap() +
            fromPack { p -> p.list("SELECT key, text FROM family_text") { it.getString(0) to it.getString(1) }.toMap() }.orEmpty()
        val people = db.core.list(
            """SELECT id, name, aka, sex, unnamed, role, era, tribe, brief, verses, first_verse, parent, link, x, y, branch, line,
                      lived, father_at, born_am, kingdom, reign_from, reign_to, reign_approx, found
               FROM person ORDER BY id""",
        ) { c ->
            val id = c.getInt(0)
            val tr = local[id]
            Person(
                id = id,
                name = tr?.first ?: c.getString(1),
                englishName = c.getString(1),
                aka = tr?.second ?: if (tr == null) c.stringOrNull(2) else null,
                sex = c.getString(3)[0],
                unnamed = c.getInt(4) != 0,
                role = c.stringOrNull(5),
                era = c.stringOrNull(6),
                tribe = c.intOrNull(7),
                brief = briefs[id] ?: c.stringOrNull(8),
                briefInEnglish = lang != "en" && id !in briefs,
                verses = c.getInt(9),
                firstVerse = c.intOrNull(10),
                parent = c.intOrNull(11),
                link = c.intOrNull(12) ?: 0,
                x = if (c.isNull(13)) 0f else c.getFloat(13),
                y = if (c.isNull(14)) 0f else c.getFloat(14),
                placed = !c.isNull(13),
                branch = c.intOrNull(15) ?: 0,
                line = c.getInt(16),
                lived = c.intOrNull(17),
                fatherAt = c.intOrNull(18),
                bornAm = c.intOrNull(19),
                kingdom = c.stringOrNull(20)?.get(0),
                reignFrom = c.intOrNull(21),
                reignTo = c.intOrNull(22),
                reignApprox = c.getInt(23) != 0,
                found = c.stringOrNull(24),
            )
        }
        val kin = db.core.list("SELECT parent, child, flags FROM person_kin") { Kin(it.getInt(0), it.getInt(1), it.getInt(2)) }
        val spouses = db.core.list("SELECT a, b, flags FROM person_spouse") { Spouse(it.getInt(0), it.getInt(1), it.getInt(2)) }
        val books = bible.books(lang)
        val lines = db.core.list("SELECT key, kind, people, refs FROM family_line ORDER BY ord") { c ->
            val key = c.getString(0)
            FamilyLine(
                key = key,
                kind = c.getString(1),
                title = texts["line.$key.title"] ?: key,
                note = texts["line.$key.note"],
                people = c.getString(2).split(',').map { it.toInt() },
                refs = bible.refLabels(org.json.JSONArray(c.getString(3)), books),
            )
        }
        Family(people, kin, spouses, lines, texts).also { cache[lang] = it }
    }

    /** The verses that name [person], in Bible order. */
    suspend fun verses(person: Int): List<Int> = withContext(Dispatchers.IO) {
        db.core.list("SELECT verse_id FROM person_verse WHERE person = ? ORDER BY verse_id", person.toString()) { it.getInt(0) }
    }

    /**
     * The person a word names: someone named in the word's verse under one of its Strong's
     * numbers ("H9003/H0121G" has a prefix before the name).
     */
    suspend fun personFor(wordId: Long, strongs: String, lang: String): Person? = withContext(Dispatchers.IO) {
        val parts = strongs.split('/', '+', ' ').filter { it.isNotBlank() }.toSet()
        val id = db.core.list(
            """SELECT p.id, p.strongs FROM person p JOIN person_verse v ON v.person = p.id
               WHERE v.verse_id = (SELECT w.verse_id FROM verse_words w WHERE w.first <= ? ORDER BY w.first DESC LIMIT 1) AND p.strongs IS NOT NULL""",
            wordId.toString(),
        ) { it.getInt(0) to it.getString(1) }
            .firstOrNull { (_, s) -> s.split(',').any { it in parts } }?.first
        id?.let { family(lang).find(it) }
    }
}

internal fun android.database.Cursor.intOrNull(index: Int): Int? = if (isNull(index)) null else getInt(index)
