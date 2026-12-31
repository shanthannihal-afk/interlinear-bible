package org.openinterlinear.bible.data

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Bigger than a file is allowed to be, or not the file it should be. */
class DamagedFile : Exception()

/** Fetches a file of this project's GitHub releases into [target]; [onProgress] goes from 0 to 1. */
suspend fun fetchFile(url: String, size: Long, limit: Long, target: File, onProgress: (Float) -> Unit) = withContext(Dispatchers.IO) {
    val conn = URL(url).openConnection() as HttpURLConnection
    try {
        conn.connectTimeout = 20_000
        conn.readTimeout = 30_000
        conn.instanceFollowRedirects = true // GitHub sends release files from another host
        conn.setRequestProperty("User-Agent", "HebrewGreekBible")
        if (conn.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${conn.responseCode}")
        val total = conn.contentLengthLong.takeIf { it > 0 } ?: size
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
                    if (done > limit) throw DamagedFile()
                    val progress = (done.toFloat() / total).coerceIn(0f, 1f)
                    if (progress - shown >= 0.02f) {
                        shown = progress
                        onProgress(progress)
                    }
                }
            }
        }
    } finally {
        conn.disconnect()
    }
}

fun sha256(file: File): String {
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
