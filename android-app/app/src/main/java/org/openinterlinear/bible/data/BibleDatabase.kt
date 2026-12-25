package org.openinterlinear.bible.data

import android.content.Context
import android.util.Log
import android.database.sqlite.SQLiteDatabase
import org.brotli.dec.BrotliInputStream
import org.json.JSONObject
import java.io.File

/**
 * The databases built by data-pipeline ship as Brotli-compressed APK assets
 * (name.db.br). On first launch, and after every app update, they are
 * decompressed into the databases directory and then opened read-only.
 * The extra Bibles come as compact text (text-<key>.txt.br), either in the APK or
 * downloaded into files/bibles/ (see [BibleDownloads]), and are built into
 * text-<key>.db here the first time one is chosen.
 */
class BibleDatabase(context: Context) {
    private val appContext = context.applicationContext
    private val dir: File = appContext.getDatabasePath(CORE).parentFile!!
    private val packs = HashMap<String, SQLiteDatabase>()
    private val texts = HashMap<String, SQLiteDatabase>()
    /** Downloaded (or imported) Bibles: text-<key>.txt.br. */
    val downloadDir = File(appContext.filesDir, "bibles")
    private var bundledTextKeys: List<String> = emptyList()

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
        val textAssets = appContext.assets.list("")?.mapNotNull { TEXT_ASSET.matchEntire(it) }.orEmpty()
        if (stale) dir.listFiles { f -> f.name.startsWith("text-") }?.forEach { it.delete() }
        prefs.edit().putLong(KEY_STAMP, stamp).apply()

        packLanguages = names.mapNotNull { PACK_NAME.matchEntire(it)?.groupValues?.get(1) }.sorted()
        bundledTextKeys = textAssets.map { it.groupValues[1] }.sorted()
        textKeys = (bundledTextKeys + downloadedKeys()).distinct().sorted()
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
    private fun textSource(key: String): () -> java.io.InputStream {
        val file = File(downloadDir, "text-$key.txt.br")
        return if (file.exists()) ({ file.inputStream() }) else ({ appContext.assets.open("text-$key.txt.br") })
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
        if (key !in bundledTextKeys) textKeys = textKeys - key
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
                    for ((id, text) in verses) {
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
        if (name == CORE) createIndexes(tmp)
        SQLiteDatabase.deleteDatabase(target)
        check(tmp.renameTo(target)) { "Could not install $name" }
    }

    // Not shipped in the APK to keep it small; built once on the phone (a few seconds).
    private fun createIndexes(file: File) {
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.execSQL("CREATE INDEX IF NOT EXISTS word_verse ON word (verse_id, pos)")
            db.execSQL("CREATE INDEX IF NOT EXISTS word_strongs ON word (strongs)")
        }
        File("${file.path}-journal").delete()
    }

    private fun open(name: String): SQLiteDatabase =
        SQLiteDatabase.openDatabase(File(dir, name).path, null, SQLiteDatabase.OPEN_READONLY)

    companion object {
        const val CORE = "bible-core.db"

        /** The meta line of a packaged Bible text (see [readText]). */
        fun readMeta(open: () -> java.io.InputStream): Map<String, String> =
            BrotliInputStream(open()).bufferedReader().use { r -> parseMeta(r.readLine() ?: error("empty file")) }

        private fun parseMeta(line: String): Map<String, String> =
            JSONObject(line).let { o -> o.keys().asSequence().associateWith { o.getString(it) } }

        /**
         * Reads a packaged Bible text: Brotli-compressed lines, the first a JSON object
         * with the meta table, then one verse per line, "id<TAB>text" where the id
         * doesn't follow on from the previous verse. [use] gets the meta and the verses
         * as a sequence that is read while it is consumed.
         */
        fun <T> readText(open: () -> java.io.InputStream, use: (Map<String, String>, Sequence<Pair<Int, String>>) -> T): T =
            BrotliInputStream(open()).bufferedReader().use { reader ->
                val meta = parseMeta(reader.readLine() ?: error("empty file"))
                var id = 0
                val verses = generateSequence { reader.readLine() }.map { line ->
                    val tab = line.indexOf('\t')
                    id = if (tab >= 0) line.substring(0, tab).toInt() else id + 1
                    id to if (tab >= 0) line.substring(tab + 1) else line
                }
                use(meta, verses)
            }
        private const val KEY_STAMP = "installed_stamp"
        private val PACK_NAME = Regex("""pack-(\w+)\.db""")
        private val TEXT_ASSET = Regex("""text-([\w-]+)\.txt\.br""")
    }
}
