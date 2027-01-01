package org.openinterlinear.bible.data

import android.content.Context
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Something of a verse that can be looked at: a commandment, an object in 3D, a real find, evidence outside the Bible, or what is recorded of a place. */
class Shown(val kind: Kind, val key: String, val name: String) {
    enum class Kind { Law, Object, Find, Evidence, Record }
}

/** One stage in the making of an object: what was done, and the verse that tells it. */
class BuildStep(val text: String, val refs: List<IntroRef>)

/** What a tribe is told to have had on its banner: the colours of the cloth, the [sign] of assets/three/signs.json and its colour, and which one of the real signs of [ObjectStore.plates] belongs to it. */
class Banner(val cloth: List<Int>, val sign: String, val ink: Int, val text: String, val refs: List<IntroRef>, val plate: Int)

/** Something on a model that has a name of its own, such as a tribe in the camp: [at] is where its name stands in the model, [look] what one looks at, [step] the stage of the making that brings it. */
class Named(val key: String, val name: String, val text: String, val refs: List<IntroRef>, val at: FloatArray, val look: FloatArray, val step: Int, val banner: Banner?)

/** An object of the Bible that can be seen in 3D, with its words in the reader's language. */
class BibleObject(
    val key: String,
    /** The part of the list it belongs to. */
    val group: String,
    val name: String,
    /** Its name in Hebrew or Greek, and how that sounds. */
    val original: String,
    /** One line for the list. */
    val short: String,
    /** Its size in words, from the Bible or from finds. */
    val measure: String,
    val about: String,
    /** What the Bible does not say, so that the model is a guess there. */
    val unsure: String,
    val refs: List<IntroRef>,
    val steps: List<BuildStep>,
    val sources: List<String>,
    /** From where it looks best, in degrees. */
    val yaw: Float,
    val pitch: Float,
    /** How near one is at first; 1 shows all of it. */
    val zoom: Float,
    /** From where one sees best inside once it is opened: yaw, pitch, zoom, and how far across and up the point looked at lies; null where any place will do. */
    val inside: List<Float>?,
    /** Whether one can walk inside it. */
    val enter: Boolean,
    /** What on it has a name; the first are the most important ones. */
    val marks: List<Named>,
    /** The object that shows the same at another time, such as the camp and the march. */
    val other: String?,
    /** What it needs: its model and the photos that its materials wear. */
    val files: List<ModelFile>,
    val inEnglish: Boolean,
)

/** One thing in which the houses built for God differ: what it is, and each of [houses] in the order of [ObjectStore.houses]. */
class Difference(val matter: String, val houses: List<BuildStep>)

/** Something that was really found, with its words in the reader's language and the photo's credit. */
class Find(
    val key: String,
    val group: String,
    val name: String,
    /** One line for the list. */
    val short: String,
    /** How old it is. */
    val date: String,
    /** Where and when it was found, and where it is now. */
    val found: String,
    val kept: String,
    val about: String,
    val refs: List<IntroRef>,
    /** The 3D models it has to do with. */
    val objects: List<String>,
    val file: ModelFile,
    val author: String,
    val license: String,
    val licenseUrl: String,
    /** The page the photo comes from, and one with more about the find. */
    val page: String,
    val more: String,
    val inEnglish: Boolean,
)

/** A photo of how a place looks today, and its credit; [year] is when it was taken, if that is known. */
class PlacePhoto(
    val key: String,
    val file: ModelFile,
    val year: String,
    val author: String,
    val license: String,
    val licenseUrl: String,
    val page: String,
)

/** A real photo in an article of "Life in Bible times", under its [section] (from 0); [words] say what it shows, [ratio] is its width against its height. */
class ArticlePhoto(val photo: PlacePhoto, val section: Int, val words: String, val ratio: Float)

/** A person or group whose work is in the app, and what it is. */
class Maker(val name: String, val works: List<Work>) {
    class Work(val name: String, val license: String, val page: String)
}

/** An event of the Bible that other writings or digs tell of too, in the reader's language. */
class Evidence(
    val key: String,
    val group: String,
    val title: String,
    val date: String,
    /** Who says it, where, and in whose translation. */
    val source: String,
    /** Its own words; empty where only newer translations exist, and [match] tells what it says. */
    val quote: String,
    /** How the two agree, and how far it goes. */
    val match: String,
    val mind: String,
    /** The passages of the Bible; the first is shown in full. */
    val refs: List<IntroRef>,
    /** The real find and the 3D model it has to do with, or empty. */
    val find: String,
    val model: String,
    val page: String,
    val inEnglish: Boolean,
)

/** A file to download, a model or the photo of a material: its name, compressed size, checksum. */
class ModelFile(val name: String, val size: Long, val sha256: String)

/**
 * The objects of the Bible in 3D. Their words and list are in the app (assets/three/objects.json and
 * objects-en.json …); the models, about half a megabyte each, and the photos of gold, wood, stone and the like
 * that they wear are the assets of a GitHub release of this project. The app fetches what an object needs
 * when the reader asks for it and keeps it on the phone. The photos of real finds (assets/finds/) and of the
 * places on the maps (assets/places/) come the same way, all of them together, or of places one by one; those of
 * plants (assets/plants/) for a whole article.
 */
class ObjectStore(context: Context, private val bible: BibleRepository) {
    private val appContext = context.applicationContext
    private val dir = File(appContext.filesDir, "three")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<String, Job>()
    private val turn = Mutex()

    sealed interface State {
        data object Available : State
        /** [progress] from 0 to 1. */
        data class Downloading(val progress: Float) : State
        data object Ready : State
    }

    private fun json(name: String, folder: String = "three") = JSONObject(appContext.assets.open("$folder/$name").bufferedReader().use { it.readText() })

    /** The texts of the page [name] in [lang]: of its downloaded pack, else of the app; null if there are none. */
    private fun ownWords(name: String, lang: String, folder: String = "three"): JSONObject? =
        bible.page(lang, name)?.let(::JSONObject) ?: runCatching { json("$name-$lang.json", folder) }.getOrNull()

    /** Texts of [lang] were downloaded or removed: read them again. */
    fun forget(lang: String) {
        if (recordCache?.first == lang) recordCache = null
        if (lawCache?.first == lang) lawCache = null
    }

    private val list by lazy { json("objects.json") }
    private val base by lazy { list.getString("base") }
    private val found by lazy { json("finds.json", "finds").getJSONArray("finds").objects() }
    private val seen by lazy { json("places.json", PLACES).getJSONArray("places").objects() }
    private val grown by lazy { json("plants.json", "plants").getJSONArray("photos").objects() }
    private fun fileOf(name: String, o: JSONObject) = ModelFile(name, o.getLong("size"), o.getString("sha256"))
    /** For every object, and for the figure of a person that stands beside the others for scale: the photos it wears, which others may wear too, and its model. */
    private val files: Map<String, List<ModelFile>> by lazy {
        val photos = list.getJSONObject("photos")
        list.getJSONArray("objects").objects().plus(list.getJSONObject("person")).associate { o ->
            val key = o.getString("key")
            val worn = o.getJSONArray("photos").let { a -> List(a.length()) { a.getString(it) } }
            key to worn.map { fileOf("$it.webp", photos.getJSONObject(it)) } + fileOf(modelOf(key), o)
        } + (FINDS to found.map(::photoOf)) + (PLACES to seen.map(::viewOf)) + seen.associate { place(it.getString("key")) to listOf(viewOf(it)) } +
            grown.groupBy({ plants(it.getString("article")) }, ::plantOf)
    }

    private val _states = MutableStateFlow(emptyMap<String, State>())
    val states: StateFlow<Map<String, State>> = _states.asStateFlow()

    private val _failed = MutableStateFlow(false)
    /** True after a download failed, until [clearFailure]. */
    val failed: StateFlow<Boolean> = _failed.asStateFlow()

    init {
        scope.launch { _states.value = files.mapValues { stateOf(it.key) } }
    }

    fun clearFailure() {
        _failed.value = false
    }

    private fun modelOf(key: String) = "$key.msh.br"
    private fun photoOf(o: JSONObject) = fileOf("find-${o.getString("key")}.webp", o)
    private fun viewOf(o: JSONObject) = fileOf("place-${o.getString("key")}.webp", o)
    private fun plantOf(o: JSONObject) = fileOf("plant-${o.getString("key")}.webp", o)
    private fun credited(o: JSONObject, file: ModelFile) =
        PlacePhoto(o.getString("key"), file, o.optString("year"), o.getString("by"), o.getString("licence"), o.optString("licenceUrl"), o.getString("page"))
    private fun kept(f: ModelFile) = File(dir, f.name)
    private fun stateOf(key: String) = if (files.getValue(key).all { kept(it).exists() }) State.Ready else State.Available

    /** The model of [key]; the photos of its materials lie beside it. */
    fun file(key: String) = File(dir, modelOf(key))

    /** The large photo of [find]. */
    fun photo(find: Find) = kept(find.file)
    fun photo(place: PlacePhoto) = kept(place.file)

    /** How much of [files] is not on the phone yet. */
    fun left(files: List<ModelFile>): Long = files.filterNot { kept(it).exists() }.sumOf { it.size }

    /** Starts downloading an object, and after it the person that stands beside it if that is not here yet. */
    fun download(key: String) {
        if (jobs[key]?.isActive == true) return
        jobs[key] = scope.launch {
            fetch(key)
            if (key.isObject()) fetch(PERSON) else if (key == PLACES) refreshPlaces()
        }
    }

    fun downloadAll() {
        if (jobs[ALL]?.isActive == true) return
        jobs[ALL] = scope.launch {
            for (key in files.keys) if (key.isObject() && !fetch(key)) break
        }
    }

    private fun String.isObject() = this != FINDS && this != PLACES && !startsWith(place("")) && !startsWith(plants(""))

    /** All the photos of places are here now, or some of them: so for each one. */
    private fun refreshPlaces() = _states.update { all -> all + seen.map { place(it.getString("key")) }.associateWith(::stateOf) }

    fun cancel(key: String) {
        jobs.remove(ALL)?.cancel()
        jobs.remove(key)?.cancel()
    }

    fun removeAll() {
        jobs.keys.toList().forEach { jobs.remove(it)?.cancel() }
        dir.deleteRecursively()
        _states.value = files.mapValues { State.Available }
    }

    /** Gets what is missing of an object; objects take turns, because they share photos. Says whether all of it is here. */
    private suspend fun fetch(key: String): Boolean {
        val need = files.getValue(key)
        if (need.all { kept(it).exists() }) return true
        set(key, State.Downloading(0f))
        try {
            turn.withLock {
                val missing = need.filterNot { kept(it).exists() }
                val all = missing.sumOf { it.size }.coerceAtLeast(1).toFloat()
                var done = 0L
                for (f in missing) {
                    val tmp = File(appContext.cacheDir, "${f.name}.tmp")
                    try {
                        fetchFile(base + f.name, f.size, f.size * 2, tmp) { set(key, State.Downloading((done + it * f.size) / all)) }
                        if (sha256(tmp) != f.sha256) throw DamagedFile()
                        dir.mkdirs()
                        tmp.copyTo(kept(f), overwrite = true)
                    } finally {
                        tmp.delete()
                    }
                    done += f.size
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (key != PERSON) _failed.value = true
        } finally {
            set(key, stateOf(key))
        }
        return stateOf(key) == State.Ready
    }

    private fun set(key: String, state: State) = _states.update { it + (key to state) }

    private val compared by lazy { json("compare.json") }
    /** The houses that were built for God, in the order of time: these can be compared with each other. */
    val houses: List<String> by lazy { compared.getJSONArray("houses").let { a -> List(a.length()) { a.getString(it) } } }

    /** Short names of [houses], for where there is little room. */
    suspend fun houseNames(lang: String): List<String> = withContext(Dispatchers.IO) {
        val names = ownWords("compare", lang)?.getJSONArray("names") ?: compared.getJSONObject("names").let { it.optJSONArray(lang) ?: it.getJSONArray("en") }
        List(names.length()) { names.getString(it) }
    }

    /** What is different about [houses]. */
    suspend fun differences(lang: String): List<Difference> = withContext(Dispatchers.IO) {
        val books = bible.books(lang)
        val words = ownWords("compare", lang)?.getJSONArray("rows") ?: compared.optJSONArray(lang) ?: compared.getJSONArray("en")
        val told = compared.getJSONArray("refs")
        List(words.length()) { row ->
            val w = words.getJSONArray(row)
            Difference(w.getString(0), List(w.length() - 1) { BuildStep(w.getString(it + 1), bible.refLabels(told.getJSONArray(row).getJSONArray(it), books)) })
        }
    }

    private val tribes by lazy { json("tribes.json") }
    private val signs by lazy { json("signs.json") }

    /** The outlines of the sign [name]: shapes made of closed lines, x and y in turn, in thousandths of its size. */
    suspend fun sign(name: String): List<List<FloatArray>> = withContext(Dispatchers.IO) {
        val shapes = signs.getJSONArray(name)
        List(shapes.length()) { i ->
            val lines = shapes.getJSONArray(i)
            List(lines.length()) { j -> lines.getJSONArray(j).let { a -> FloatArray(a.length()) { a.getDouble(it).toFloat() } } }
        }
    }

    /** The photo of the signs of the tribes on a door in Israel, [PLATES_ACROSS] in a row; it comes with the models that need it. */
    suspend fun plates(): PlacePhoto = withContext(Dispatchers.IO) {
        val o = tribes.getJSONObject("photo")
        PlacePhoto(PLATES, fileOf("$PLATES.webp", list.getJSONObject("photos").getJSONObject(PLATES)), o.getString("year"), o.getString("by"), o.getString("licence"), o.getString("licenceUrl"), o.getString("page"))
    }

    /** The names on a model: [places] are their keys, each with x, y, z and the step that brings it, and what one looks at if that is somewhere else. */
    private fun marks(places: JSONObject?, lang: String, refs: (JSONArray?) -> List<IntroRef>): List<Named> {
        val words = (places ?: return emptyList()).let { ownWords("tribes", lang) ?: tribes.optJSONObject(lang) ?: tribes.getJSONObject("en") }
        val all = tribes.getJSONObject("marks")
        return places.keys().asSequence().map { key ->
            val w = words.getJSONObject(key)
            val o = all.getJSONObject(key)
            val at = places.getJSONArray(key)
            val tag = point(at, 0)
            Named(
                key, w.getString("name"), w.getString("text"), refs(o.getJSONArray("refs")), tag, if (at.length() > 4) point(at, 4) else tag, at.getInt(3),
                o.optJSONObject("banner")?.let { b ->
                    val cloth = b.getJSONArray("cloth")
                    Banner(List(cloth.length()) { colour(cloth.getString(it)) }, b.getString("sign"), colour(b.getString("ink")), w.getString("sign"), refs(b.getJSONArray("refs")), b.getInt("plate"))
                },
            )
        }.toList()
    }

    private fun point(a: JSONArray, from: Int) = FloatArray(3) { a.getDouble(from + it).toFloat() }
    private fun colour(hex: String) = hex.toInt(16) or (0xFF shl 24)

    /** Every object, in the order of the list. */
    suspend fun objects(lang: String): List<BibleObject> = withContext(Dispatchers.IO) {
        val books = bible.books(lang)
        val english = json("objects-en.json")
        val own = if (lang == "en") english else ownWords("objects", lang)
        fun refs(a: JSONArray?) = a?.let { bible.refLabels(it, books) }.orEmpty()
        list.getJSONArray("objects").objects().map { o ->
            val key = o.getString("key")
            val words = own?.optJSONObject(key) ?: english.getJSONObject(key)
            val told = o.optJSONArray("steps")
            BibleObject(
                key, o.getString("group"), words.getString("name"), o.getString("original"), words.getString("short"), words.getString("measure"),
                words.getString("about"), words.getString("unsure"), refs(o.getJSONArray("refs")),
                words.optJSONArray("steps")?.let { a -> List(a.length()) { BuildStep(a.getString(it), refs(told?.optJSONArray(it))) } }.orEmpty(),
                o.getJSONArray("sources").let { a -> List(a.length()) { a.getString(it) } },
                o.getDouble("yaw").toFloat(), o.getDouble("pitch").toFloat(), o.optDouble("zoom", 1.0).toFloat(),
                o.optJSONArray("inside")?.let { a -> List(a.length()) { a.getDouble(it).toFloat() } }, o.optBoolean("enter"),
                marks(o.optJSONObject("marks"), lang, ::refs), o.optString("other").ifEmpty { null }, files.getValue(key), own?.has(key) != true,
            )
        }
    }

    /** Every find, in the order of the list. */
    suspend fun finds(lang: String): List<Find> = withContext(Dispatchers.IO) {
        val books = bible.books(lang)
        val english = json("finds-en.json", "finds")
        val own = if (lang == "en") english else ownWords("finds", lang, "finds")
        found.map { o ->
            val key = o.getString("key")
            val words = own?.optJSONObject(key) ?: english.getJSONObject(key)
            Find(
                key, o.getString("group"), words.getString("name"), words.getString("short"), words.getString("date"), words.getString("found"), words.getString("kept"),
                words.getString("about"), bible.refLabels(o.getJSONArray("refs"), books), o.getJSONArray("objects").let { a -> List(a.length()) { a.getString(it) } },
                photoOf(o), o.getString("by"), o.getString("licence"), o.optString("licenceUrl"), o.getString("page"), o.getString("more"), own?.has(key) != true,
            )
        }
    }

    /** The photos of places, by the place's key. */
    suspend fun places(): Map<String, PlacePhoto> = withContext(Dispatchers.IO) {
        seen.associate { o -> o.getString("key") to credited(o, viewOf(o)) }
    }

    /** The photos of plants: those of an [article] of "Life in Bible times", or all of them. */
    suspend fun articlePhotos(lang: String, article: String? = null): List<ArticlePhoto> = withContext(Dispatchers.IO) {
        grown.filter { article == null || it.getString("article") == article }.map { o ->
            val say = o.getJSONObject("say")
            ArticlePhoto(credited(o, plantOf(o)), o.getInt("section"), say.optString(lang, say.getString("en")), o.getInt("width").toFloat() / o.getInt("height"))
        }
    }

    /**
     * Everybody who made a picture of the app, by name, each with all that is theirs; [placeNames] are the names of the
     * places by key. Then the makers of the software and fonts.
     */
    suspend fun makers(lang: String, placeNames: Map<String, String>): Pair<List<Maker>, List<Maker>> = withContext(Dispatchers.IO) {
        fun all(works: List<Pair<String, Maker.Work>>) =
            works.groupBy({ it.first }, { it.second }).map { (by, w) -> Maker(by, w) }.sortedBy { it.name.lowercase() }
        val own = json("credits.json")
        fun read(key: String) = own.getJSONArray(key).let { a -> List(a.length()) { a.getJSONArray(it) } }.map { it.getString(1) to Maker.Work(it.getString(0), it.getString(2), it.getString(3)) }
        val photos = finds(lang).map { it.author to Maker.Work(it.name, it.license, it.page) } +
            places().values.map { it.author to Maker.Work(placeNames[it.key] ?: it.key, it.license, it.page) } +
            articlePhotos(lang).map { it.photo.author to Maker.Work(it.words, it.photo.license, it.photo.page) }
        all(photos + read("pictures")) to all(read("software"))
    }

    /** The evidence outside the Bible, in the order of events. */
    suspend fun evidence(lang: String): List<Evidence> = withContext(Dispatchers.IO) {
        val books = bible.books(lang)
        val english = json("evidence-en.json", FINDS)
        val own = if (lang == "en") english else ownWords("evidence", lang, FINDS)
        json("evidence.json", FINDS).getJSONArray("evidence").objects().map { o ->
            val key = o.getString("key")
            val words = own?.optJSONObject(key) ?: english.getJSONObject(key)
            Evidence(
                key, o.getString("group"), words.getString("title"), words.getString("when"), words.getString("source"), words.getString("quote"),
                words.getString("match"), words.getString("mind"), bible.refLabels(o.getJSONArray("refs"), books), o.getString("find"), o.getString("model"),
                o.getString("page"), own?.has(key) != true,
            )
        }
    }

    /** Land, wells, miracles and houses, place by place. */
    suspend fun records(lang: String): Records = withContext(Dispatchers.IO) {
        recordCache?.takeIf { it.first == lang }?.second ?: run {
            val books = bible.books(lang)
            val english = json("records-en.json", RECORDS)
            val own = if (lang == "en") english else ownWords("records", lang, RECORDS)
            readRecords(json("records.json", RECORDS), own, english, bible.atlas(lang)) { bible.refLabels(it, books) }.also { recordCache = lang to it }
        }
    }
    @Volatile private var recordCache: Pair<String, Records>? = null

    /** The commandments: the ten, and the other laws of Moses by topic. */
    suspend fun laws(lang: String): Laws = withContext(Dispatchers.IO) {
        lawCache?.takeIf { it.first == lang }?.second ?: run {
            val books = bible.books(lang)
            val own = if (lang == "en") null else ownWords("law", lang, LAW)
            readLaws(json("law.json", LAW), own ?: json("law-en.json", LAW), own == null) { bible.refLabels(it, books) }.also { lawCache = lang to it }
        }
    }
    @Volatile private var lawCache: Pair<String, Laws>? = null

    /** What the app can show of a verse: the commandments, the objects, the finds, the evidence and the places that name it among their verses. */
    suspend fun ofVerse(verseId: Int, lang: String): List<Shown> {
        fun List<IntroRef>.tell() = any { verseId in it.verseId..it.end }
        return laws(lang).of(verseId).map { (key, title) -> Shown(Shown.Kind.Law, key, title) } +
            objects(lang).filter { it.refs.tell() }.map { Shown(Shown.Kind.Object, it.key, it.name) } +
            finds(lang).filter { it.refs.tell() }.map { Shown(Shown.Kind.Find, it.key, it.name) } +
            evidence(lang).filter { it.refs.tell() }.map { Shown(Shown.Kind.Evidence, it.key, it.title) } +
            records(lang).all.filter { it.allRefs.tell() }.map { r -> Shown(Shown.Kind.Record, r.key, r.items.firstOrNull { it.refs.tell() }?.name ?: r.name) }
    }

    private fun JSONArray.objects() = List(length()) { getJSONObject(it) }

    companion object {
        const val PERSON = "person"
        /** All the photos of real finds, which are downloaded together. */
        const val FINDS = "finds"
        /** The same of how the places look today. */
        const val PLACES = "places"
        /** What the photo of one place is downloaded as. */
        fun place(key: String) = "place:$key"
        /** What the photos of plants of one article are downloaded as. */
        fun plants(article: String) = "plants:$article"
        /** The photo with the signs of the tribes, and how many of them stand in a row. */
        const val PLATES = "tribes"
        const val PLATES_ACROSS = 4
        private const val ALL = "*"
        private const val RECORDS = "records"
        private const val LAW = "law"
    }
}
