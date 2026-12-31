package org.openinterlinear.bible.data

import android.content.Context
import android.util.Log
import android.database.sqlite.SQLiteDatabase
import org.brotli.dec.BrotliInputStream
import org.json.JSONObject
import java.io.File
import java.io.InputStream

/**
 * The databases built by data-pipeline ship as Brotli-compressed APK assets
 * (name.db.br). On first launch, and after every app update, they are
 * decompressed into the databases directory and then opened read-only.
 * The extra Bibles come as compact text (text-<key>.txt.br), either in the APK or
 * downloaded into files/bibles/ (see [BibleDownloads]), and are built into
 * text-<key>.db here the first time one is chosen. Several Bibles of one language
 * share a file in the APK, texts-<key>_<key>….txt.br, with their lines in turn.
 */
class BibleDatabase(context: Context) {
    private val appContext = context.applicationContext
    private val dir: File = appContext.getDatabasePath(CORE).parentFile!!
    private val packs = HashMap<String, SQLiteDatabase>()
    private val texts = HashMap<String, SQLiteDatabase>()
    /** Downloaded (or imported) Bibles: text-<key>.txt.br. */
    val downloadDir = File(appContext.filesDir, "bibles")
    /** The Bibles in the APK, and where each one's text is. */
    private var bundledTexts: Map<String, TextSource> = emptyMap()

    @Volatile
    var installed = false
        private set

    /** Languages with a bundled pack-<lang>.db. Valid after [install]. */
    var packLanguages: List<String> = emptyList()
        private set

    /** Keys ("en-kjv", "en-asv"…) of the extra Bibles on the phone, in the APK or downloaded. Valid after [install]. */
    @Volatile
    var textKeys: List<String> = emptyList()
        private set

    private fun downloadedKeys(): List<String> =
        downloadDir.list()?.mapNotNull { TEXT_ASSET.matchEntire(it)?.groupValues?.get(1) }.orEmpty()

    fun isDownloaded(key: String) = File(downloadDir, "text-$key.txt.br").exists()

    val core: SQLiteDatabase by lazy {
        check(installed) { "install() must be called first" }
        open(CORE)
    }

    /** Blocking; call from a background thread before any query. */
    @Synchronized
    fun install() {
        if (installed) return
        val names = appContext.assets.list("")?.filter { it.endsWith(".db.br") }?.map { it.removeSuffix(".br") }.orEmpty()
        check(CORE in names) { "$CORE is missing from the APK. Run the data pipeline, then rebuild." }

        val prefs = appContext.getSharedPreferences("database", Context.MODE_PRIVATE)
        @Suppress("DEPRECATION")
        val stamp = appContext.packageManager.getPackageInfo(appContext.packageName, 0).lastUpdateTime
        val stale = prefs.getLong(KEY_STAMP, -1L) != stamp

        dir.mkdirs()
        for (name in names) {
            val target = File(dir, name)
            if (stale || !target.exists()) copyAsset(name, target)
        }
        // The extra Bibles are built the first time one is chosen (see [text]); after an
        // update, drop the old ones so they are built again from the new data.
        if (stale) dir.listFiles { f -> f.name.startsWith("text-") }?.forEach { it.delete() }
        prefs.edit().putLong(KEY_STAMP, stamp).apply()

        packLanguages = names.mapNotNull { PACK_NAME.matchEntire(it)?.groupValues?.get(1) }.sorted()
        bundledTexts = appContext.assets.list("").orEmpty().flatMap { name ->
            val keys = keysIn(name)
            keys.mapIndexed { i, key -> key to TextSource({ appContext.assets.open(name) }, i, keys.size) }
        }.toMap()
        textKeys = (bundledTexts.keys + downloadedKeys()).distinct().sorted()
        installed = true
    }

    @Synchronized
    fun pack(lang: String): SQLiteDatabase? {
        if (lang !in packLanguages) return null
        return packs.getOrPut(lang) { open("pack-$lang.db") }
    }

    /** Extra Bible [key], built from its packaged text the first time it is needed (a few seconds). */
    @Synchronized
    fun text(key: String): SQLiteDatabase? {
        if (key !in textKeys) return null
        return texts.getOrPut(key) {
            val file = File(dir, "text-$key.db")
            if (!file.exists()) buildText(key, file)
            open(file.name)
        }
    }

    private val textMetas = HashMap<String, Map<String, String>>()

    /** The meta table of extra Bible [key] (name, licence, copyright…) without building it. */
    @Synchronized
    fun textMeta(key: String): Map<String, String> = textMetas.getOrPut(key) {
        if (key !in textKeys) return emptyMap()
        readMeta(textSource(key))
    }

    /** The packaged text of Bible [key]: the downloaded file, else the APK asset. */
    private fun textSource(key: String): TextSource {
        val file = File(downloadDir, "text-$key.txt.br")
        return if (file.exists()) TextSource({ file.inputStream() }) else bundledTexts.getValue(key)
    }

    /**
     * Adds a downloaded or imported Bible: [file] (already checked) becomes
     * files/bibles/text-<key>.txt.br, replacing any older copy.
     */
    @Synchronized
    fun addDownloaded(key: String, file: File) {
        forget(key)
        downloadDir.mkdirs()
        val target = File(downloadDir, "text-$key.txt.br")
        target.delete()
        check(file.renameTo(target) || file.copyTo(target, overwrite = true).exists()) { "Could not save $key" }
        file.delete()
        if (installed) textKeys = (textKeys + key).distinct().sorted()
    }

    /** Removes a downloaded Bible and the database built from it. Bibles in the APK stay. */
    @Synchronized
    fun removeDownloaded(key: String) {
        forget(key)
        File(downloadDir, "text-$key.txt.br").delete()
        if (key !in bundledTexts) textKeys = textKeys - key
    }

    private fun forget(key: String) {
        texts.remove(key)?.close()
        textMetas.remove(key)
        File(dir, "text-$key.db").delete()
    }

    /**
     * Builds text-<key>.db from the compact text made by data-pipeline/src/package.mjs:
     * a JSON meta line, then one verse per line; "id<TAB>text" where the verse id
     * doesn't follow the previous one.
     */
    /** What the list of downloads puts right in the released file of Bible [key], if anything. */
    private fun corrections(key: String, meta: Map<String, String>): Corrections? {
        val root = JSONObject(appContext.assets.open(BibleDownloads.CATALOG).bufferedReader().use { it.readText() })
        if (meta["data_version"] != root.getString("tag")) return null
        val list = root.getJSONArray("bibles")
        val fix = (0 until list.length()).map { list.getJSONObject(it) }.firstOrNull { it.getString("key") == key }
            ?.optJSONObject("fix") ?: return null
        val drop = fix.getJSONArray("drop")
        val moves = fix.getJSONArray("moves")
        val texts = fix.getJSONObject("texts")
        return Corrections(
            drop = (0 until drop.length()).mapTo(HashSet()) { drop.getInt(it) },
            moves = (0 until moves.length()).map { i ->
                moves.getJSONArray(i).let { Corrections.Move(it.getInt(0)..it.getInt(1), it.getInt(2)) }
            },
            texts = texts.keys().asSequence().associate { it.toInt() to texts.getString(it) },
        )
    }

    private fun buildText(key: String, target: File) {
        val started = System.currentTimeMillis()
        val tmp = File(dir, "${target.name}.tmp")
        tmp.delete()
        SQLiteDatabase.openOrCreateDatabase(tmp, null).use { db ->
            // A temporary file renamed when complete: no journal or syncing needed.
            db.rawQuery("PRAGMA journal_mode = OFF", null).close()
            db.execSQL("PRAGMA synchronous = OFF")
            db.execSQL("CREATE TABLE meta (key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL)")
            db.execSQL("CREATE TABLE verse_text (verse_id INTEGER PRIMARY KEY NOT NULL, text TEXT NOT NULL)")
            db.beginTransaction()
            try {
                readText(textSource(key)) { meta, verses ->
                    val m = db.compileStatement("INSERT INTO meta VALUES (?, ?)")
                    for ((k, v) in meta) {
                        m.bindString(1, k)
                        m.bindString(2, v)
                        m.executeInsert()
                    }
                    val v = db.compileStatement("INSERT INTO verse_text VALUES (?, ?)")
                    for ((id, text) in corrections(key, meta)?.apply(verses) ?: verses) {
                        v.bindLong(1, id.toLong())
                        v.bindString(2, text)
                        v.executeInsert()
                    }
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        File(dir, "${tmp.name}-journal").delete()
        target.delete()
        check(tmp.renameTo(target)) { "Could not install ${target.name}" }
        Log.i("BibleDatabase", "built ${target.name} in ${System.currentTimeMillis() - started} ms")
    }

    /**
     * Unpacks a database under a temporary name and renames it when it is complete. Android
     * may close the app at any point here; SQLite would apply a journal left by that to the
     * next copy and ruin it, so what an earlier run left behind is deleted with the old file.
     */
    private fun copyAsset(name: String, target: File) {
        val tmp = File(dir, "$name.tmp")
        SQLiteDatabase.deleteDatabase(tmp)
        BrotliInputStream(appContext.assets.open("$name.br")).use { input ->
            tmp.outputStream().use { output -> input.copyTo(output, 1 shl 16) }
        }
        if (name == CORE) complete(tmp)
        SQLiteDatabase.deleteDatabase(target)
        check(tmp.renameTo(target)) { "Could not install $name" }
    }

    /**
     * Adds what can be worked out from the rest and is not shipped in the APK, to keep that small; once, a few seconds.
     * The words of the Bible are numbered from the first to the last, so how many each verse has says which are its own.
     */
    private fun complete(file: File) {
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            // It is a temporary file until it is complete: no journal or syncing needed.
            db.rawQuery("PRAGMA journal_mode = OFF", null).use { it.moveToFirst() }
            db.execSQL("PRAGMA synchronous = OFF")
            db.beginTransaction()
            try {
                db.execSQL("CREATE TABLE verse_words (first INTEGER PRIMARY KEY NOT NULL, last INTEGER NOT NULL, verse_id INTEGER NOT NULL)")
                var next = db.rawQuery("SELECT MIN(id) FROM word", null).use { it.moveToFirst(); it.getLong(0) }
                db.compileStatement("INSERT INTO verse_words VALUES (?, ?, ?)").use { add ->
                    db.rawQuery("SELECT id, words FROM verse WHERE words > 0 ORDER BY id", null).use { v ->
                        while (v.moveToNext()) {
                            add.bindLong(1, next)
                            next += v.getLong(1)
                            add.bindLong(2, next - 1)
                            add.bindLong(3, v.getLong(0))
                            add.executeInsert()
                        }
                    }
                }
                val last = db.rawQuery("SELECT MAX(id) FROM word", null).use { it.moveToFirst(); it.getLong(0) }
                check(next == last + 1) { "the words do not fit the verses" }
                db.execSQL("CREATE UNIQUE INDEX verse_words_verse ON verse_words (verse_id)")
                db.execSQL("CREATE INDEX word_strongs ON word (strongs)")
                db.execSQL("CREATE INDEX sense_entry ON sense (entry)")
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        File("${file.path}-journal").delete()
    }

    private fun open(name: String): SQLiteDatabase =
        SQLiteDatabase.openDatabase(File(dir, name).path, null, SQLiteDatabase.OPEN_READONLY)

    companion object {
        const val CORE = "bible-core.db"

        /** The meta line of a packaged Bible text (see [readText]). */
        fun readMeta(source: TextSource): Map<String, String> = source.lines { parseMeta(it.first()) }

        private fun parseMeta(line: String): Map<String, String> =
            JSONObject(line).let { o -> o.keys().asSequence().associateWith { o.getString(it) } }

        /**
         * Reads a packaged Bible text: Brotli-compressed lines, the first a JSON object
         * with the meta table, then one verse per line, "id<TAB>text" where the id
         * doesn't follow on from the previous verse. [use] gets the meta and the verses
         * as a sequence that is read while it is consumed.
         */
        fun <T> readText(source: TextSource, use: (Map<String, String>, Sequence<Pair<Int, String>>) -> T): T =
            source.lines { all ->
                val lines = all.iterator()
                val meta = parseMeta(lines.next())
                var id = 0
                val verses = lines.asSequence().map { line ->
                    val tab = line.indexOf('\t')
                    id = if (tab >= 0) line.substring(0, tab).toInt() else id + 1
                    id to if (tab >= 0) line.substring(tab + 1) else line
                }
                use(meta, verses)
            }
        private const val KEY_STAMP = "installed_stamp"
        private val PACK_NAME = Regex("""pack-(\w+)\.db""")
        private val TEXT_ASSET = Regex("""text-([\w-]+)\.txt\.br""")
        private val TEXTS_ASSET = Regex("""texts-([\w-]+)\.txt\.br""")

        /** The Bibles in the asset [name], in the order of their lines; none if it isn't a text. */
        fun keysIn(name: String): List<String> =
            (TEXT_ASSET.matchEntire(name) ?: TEXTS_ASSET.matchEntire(name))?.groupValues?.get(1)?.split('_').orEmpty()
    }
}

/**
 * Verses that a released Bible file has under a number the app doesn't use for them
 * (data-pipeline/src/renumber.mjs explains why and makes this list).
 */
class Corrections(private val drop: Set<Int>, private val moves: List<Move>, private val texts: Map<Int, String>) {
    /** The verses with these ids belong [by] further on. */
    class Move(val ids: IntRange, val by: Int)

    /** [verses] under the right numbers; each id comes once, but not always in order. */
    fun apply(verses: Sequence<Pair<Int, String>>): Sequence<Pair<Int, String>> =
        verses.filter { (id, _) -> id !in drop }
            .map { (id, text) -> id + (moves.firstOrNull { id in it.ids }?.by ?: 0) to text } +
            texts.asSequence().map { it.key to it.value }
}

/** A packaged Bible text: every [of]th line from line [at] of the Brotli file that [open] gives. */
class TextSource(private val open: () -> InputStream, private val at: Int = 0, private val of: Int = 1) {
    /** Gives [use] the lines, read while they are consumed. */
    fun <T> lines(use: (Sequence<String>) -> T): T = BrotliInputStream(open()).bufferedReader().use { reader ->
        use(reader.lineSequence().filterIndexed { i, _ -> i % of == at }.takeWhile { it != END })
    }

    private companion object {
        /** Stands where a Bible of the file has no more lines and a longer one goes on. */
        const val END = "\u0004"
    }
}
