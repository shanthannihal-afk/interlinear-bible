package org.openinterlinear.bible.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * The free Bibles that are not inside the APK. data-pipeline/src/package.mjs lists them
 * in the asset bibles.json (with each file's size and SHA-256) and the files are the
 * assets of a GitHub release of this project. The app fetches one only when the reader
 * taps Download; nothing else goes over the internet. A Bible can also be added from a
 * file shared by someone else (WhatsApp, Bluetooth…), for phones without data.
 */
class BibleDownloads(context: Context, private val db: BibleDatabase) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = java.util.concurrent.ConcurrentHashMap<String, Job>()
    @Volatile private var allJob: Job? = null

    data class Entry(
        val key: String,
        val lang: String,
        val short: String,
        val translation: String,
        val license: String,
        val notice: String,
        /** "all", "ot" or "nt". */
        val testament: String,
        val verses: Int,
        val size: Long,
        val sha256: String,
        val url: String,
    )

    sealed interface State {
        data object Available : State
        /** [progress] from 0 to 1. */
        data class Downloading(val progress: Float) : State
        data object Downloaded : State
    }

    enum class Problem { NETWORK, DAMAGED, NOT_A_BIBLE }

    class Failure(val problem: Problem, cause: Throwable? = null) : Exception(problem.name, cause)

    val catalog: List<Entry> by lazy {
        val root = JSONObject(appContext.assets.open(CATALOG).bufferedReader().use { it.readText() })
        val list = root.getJSONArray("bibles")
        (0 until list.length()).map { i ->
            val o = list.getJSONObject(i)
            Entry(
                key = o.getString("key"), lang = o.getString("lang"), short = o.getString("short"),
                translation = o.getString("translation"), license = o.getString("license"),
                notice = o.getString("notice"), testament = o.getString("testament"), verses = o.getInt("verses"),
                size = o.getLong("size"), sha256 = o.getString("sha256"), url = o.getString("url"),
            )
        }
    }

    private val _states = MutableStateFlow(emptyMap<String, State>())
    /** The state of each Bible in [catalog], by key. */
    val states: StateFlow<Map<String, State>> = _states.asStateFlow()

    private val _changes = MutableStateFlow(0)
    /** Goes up each time a Bible is added or removed, so lists of Bibles can reload. */
    val changes: StateFlow<Int> = _changes.asStateFlow()

    private val _failures = MutableStateFlow<Pair<String, Problem>?>(null)
    /** The last download that failed (key, why), until [clearFailure]. */
    val failures: StateFlow<Pair<String, Problem>?> = _failures.asStateFlow()

    init {
        scope.launch {
            _states.value = catalog.associate { it.key to if (db.isDownloaded(it.key)) State.Downloaded else State.Available }
        }
    }

    fun clearFailure() {
        _failures.value = null
    }

    /** Starts downloading [key] in the background; [states] shows the progress. */
    fun download(key: String) {
        val entry = catalog.firstOrNull { it.key == key } ?: return
        if (jobs[key]?.isActive == true) return
        set(key, State.Downloading(0f))
        jobs[key] = scope.launch {
            val tmp = File(appContext.cacheDir, "download-$key.tmp")
            try {
                fetch(entry, tmp)
                if (sha256(tmp) != entry.sha256) throw Failure(Problem.DAMAGED)
                db.addDownloaded(key, tmp)
                set(key, State.Downloaded)
                _changes.update { it + 1 }
            } catch (e: Exception) {
                set(key, if (db.isDownloaded(key)) State.Downloaded else State.Available)
                if (e !is kotlinx.coroutines.CancellationException) {
                    _failures.value = key to ((e as? Failure)?.problem ?: Problem.NETWORK)
                }
            } finally {
                tmp.delete()
            }
        }
    }

    fun cancel(key: String) {
        jobs.remove(key)?.cancel()
    }

    /**
     * Downloads every Bible in the catalog that is not on the phone yet, one after another, so they
     * can all be read offline later. Stops at the first one that fails or is stopped.
     */
    fun downloadAll() {
        if (allJob?.isActive == true) return
        allJob = scope.launch {
            for (entry in catalog) {
                if (db.isDownloaded(entry.key)) continue
                download(entry.key)
                jobs[entry.key]?.join()
                if (!db.isDownloaded(entry.key)) break
            }
        }
    }

    private suspend fun fetch(entry: Entry, target: File) = withContext(Dispatchers.IO) {
        val conn = URL(entry.url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 20_000
            conn.readTimeout = 30_000
            conn.instanceFollowRedirects = true // GitHub sends release files from another host
            conn.setRequestProperty("User-Agent", "HebrewGreekBible")
            if (conn.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${conn.responseCode}")
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: entry.size
            conn.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(32 * 1024)
                    var done = 0L
                    var shown = 0f
                    while (true) {
                        ensureActive()
                        val n = input.read(buffer)
                        if (n < 0) break
                        output.write(buffer, 0, n)
                        done += n
                        if (done > MAX_SIZE) throw Failure(Problem.DAMAGED)
                        val progress = (done.toFloat() / total).coerceIn(0f, 1f)
                        if (progress - shown >= 0.02f) {
                            shown = progress
                            set(entry.key, State.Downloading(progress))
                        }
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Adds a Bible from a file someone shared. It must be one of the Bibles in [catalog]:
     * the exact file from GitHub, or one that reads as that Bible in full.
     */
    suspend fun import(uri: Uri): Entry = withContext(Dispatchers.IO) {
        val tmp = File(appContext.cacheDir, "import.tmp")
        try {
            val input = appContext.contentResolver.openInputStream(uri) ?: throw Failure(Problem.NOT_A_BIBLE)
            input.use { i ->
                tmp.outputStream().use { o ->
                    val buffer = ByteArray(32 * 1024)
                    var copied = 0L
                    while (true) {
                        val n = i.read(buffer)
                        if (n < 0) break
                        copied += n
                        if (copied > MAX_SIZE) throw Failure(Problem.NOT_A_BIBLE)
                        o.write(buffer, 0, n)
                    }
                }
            }
            val meta = runCatching { BibleDatabase.readMeta { tmp.inputStream() } }.getOrNull()
                ?: throw Failure(Problem.NOT_A_BIBLE)
            val entry = catalog.firstOrNull { it.key == meta["key"] } ?: throw Failure(Problem.NOT_A_BIBLE)
            if (sha256(tmp) != entry.sha256) {
                // Not byte for byte the file this version knows (it may come from another
                // version of the app): accept it only if it reads as that whole Bible.
                val count = runCatching {
                    BibleDatabase.readText({ tmp.inputStream() }) { m, verses ->
                        if (m["translation"] != entry.translation) -1 else verses.count()
                    }
                }.getOrDefault(-1)
                if (count < entry.verses * 95 / 100) throw Failure(Problem.DAMAGED)
            }
            db.addDownloaded(entry.key, tmp)
            set(entry.key, State.Downloaded)
            _changes.update { it + 1 }
            entry
        } finally {
            tmp.delete()
        }
    }

    fun remove(key: String) {
        cancel(key)
        db.removeDownloaded(key)
        set(key, State.Available)
        _changes.update { it + 1 }
    }

    /** A share sheet for the downloaded file of [key], so another phone can add it without data. */
    fun shareIntent(key: String, message: String): Intent? {
        val source = File(db.downloadDir, "text-$key.txt.br")
        if (!source.exists()) return null
        val dir = File(appContext.cacheDir, "shared").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val copy = source.copyTo(File(dir, "HebrewGreekBible-$key.hgbible"), overwrite = true)
        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.files", copy)
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/octet-stream")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_TEXT, message)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(send, null)
    }

    private fun set(key: String, state: State) = _states.update { it + (key to state) }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val CATALOG = "bibles.json"
        /** Far more than any Bible file (about 1 MB), to stop a wrong file filling the phone. */
        const val MAX_SIZE = 20L * 1024 * 1024
    }
}
