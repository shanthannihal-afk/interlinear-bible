package org.openinterlinear.bible.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.brotli.dec.BrotliInputStream
import java.io.File

/**
 * The databases built by data-pipeline ship as Brotli-compressed APK assets
 * (name.db.br). On first launch, and after every app update, they are
 * decompressed into the databases directory and then opened read-only.
 */
class BibleDatabase(context: Context) {
    private val appContext = context.applicationContext
    private val dir: File = appContext.getDatabasePath(CORE).parentFile!!
    private val packs = HashMap<String, SQLiteDatabase>()

    @Volatile
    private var installed = false

    /** Languages with a bundled pack-<lang>.db. Valid after [install]. */
    var packLanguages: List<String> = emptyList()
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
        createIndexes(File(dir, CORE))
        prefs.edit().putLong(KEY_STAMP, stamp).apply()

        packLanguages = names.mapNotNull { PACK_NAME.matchEntire(it)?.groupValues?.get(1) }.sorted()
        installed = true
    }

    @Synchronized
    fun pack(lang: String): SQLiteDatabase? {
        if (lang !in packLanguages) return null
        return packs.getOrPut(lang) { open("pack-$lang.db") }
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
    }
}
