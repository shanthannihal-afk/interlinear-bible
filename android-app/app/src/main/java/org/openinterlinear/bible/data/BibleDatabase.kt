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
 * The extra Bibles ship as compact text (text-<key>.txt.br) and are built into
 * text-<key>.db here.
 */
class BibleDatabase(context: Context) {
    private val appContext = context.applicationContext
    private val dir: File = appContext.getDatabasePath(CORE).parentFile!!
    private val packs = HashMap<String, SQLiteDatabase>()
    private val texts = HashMap<String, SQLiteDatabase>()

    @Volatile
    private var installed = false

    /** Languages with a bundled pack-<lang>.db. Valid after [install]. */
    var packLanguages: List<String> = emptyList()
        private set

    /** Keys ("en-kjv", "te-otcv"…) of the extra Bibles. Valid after [install]. */
    var textKeys: List<String> = emptyList()
        private set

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
        createIndexes(File(dir, CORE))
        prefs.edit().putLong(KEY_STAMP, stamp).apply()

        packLanguages = names.mapNotNull { PACK_NAME.matchEntire(it)?.groupValues?.get(1) }.sorted()
        textKeys = textAssets.map { it.groupValues[1] }.sorted()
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
            if (!file.exists()) buildText("text-$key.txt.br", file)
            open(file.name)
        }
    }

    private val textMetas = HashMap<String, Map<String, String>>()

    /** The meta table of extra Bible [key] (name, licence, copyright…) without building it. */
    @Synchronized
    fun textMeta(key: String): Map<String, String> = textMetas.getOrPut(key) {
        if (key !in textKeys) return emptyMap()
        val json = BrotliInputStream(appContext.assets.open("text-$key.txt.br")).bufferedReader().use { it.readLine() }
        JSONObject(json).let { o -> o.keys().asSequence().associateWith { o.getString(it) } }
    }

    /**
     * Builds text-<key>.db from the compact text made by data-pipeline/src/package.mjs:
     * a JSON meta line, then one verse per line; "id<TAB>text" where the verse id
     * doesn't follow the previous one.
     */
    private fun buildText(asset: String, target: File) {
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
                BrotliInputStream(appContext.assets.open(asset)).bufferedReader().use { reader ->
                    val meta = JSONObject(reader.readLine())
                    val m = db.compileStatement("INSERT INTO meta VALUES (?, ?)")
                    for (key in meta.keys()) {
                        m.bindString(1, key)
                        m.bindString(2, meta.getString(key))
                        m.executeInsert()
                    }
                    val v = db.compileStatement("INSERT INTO verse_text VALUES (?, ?)")
                    var id = 0L
                    reader.forEachLine { line ->
                        val tab = line.indexOf('\t')
                        id = if (tab >= 0) line.substring(0, tab).toLong() else id + 1
                        v.bindLong(1, id)
                        v.bindString(2, if (tab >= 0) line.substring(tab + 1) else line)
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

    private fun copyAsset(name: String, target: File) {
        val tmp = File(dir, "$name.tmp")
        BrotliInputStream(appContext.assets.open("$name.br")).use { input ->
            tmp.outputStream().use { output -> input.copyTo(output, 1 shl 16) }
        }
        target.delete()
        check(tmp.renameTo(target)) { "Could not install $name" }
    }

    // Not shipped in the APK to keep it small; built once on the phone (a few seconds).
    private fun createIndexes(file: File) {
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.execSQL("CREATE INDEX IF NOT EXISTS word_verse ON word (verse_id, pos)")
            db.execSQL("CREATE INDEX IF NOT EXISTS word_strongs ON word (strongs)")
        }
    }

    private fun open(name: String): SQLiteDatabase =
        SQLiteDatabase.openDatabase(File(dir, name).path, null, SQLiteDatabase.OPEN_READONLY)

    companion object {
        const val CORE = "bible-core.db"
        private const val KEY_STAMP = "installed_stamp"
        private val PACK_NAME = Regex("""pack-(\w+)\.db""")
        private val TEXT_ASSET = Regex("""text-([\w-]+)\.txt\.br""")
    }
}
