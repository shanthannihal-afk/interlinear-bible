package org.openinterlinear.bible

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** What the app was doing when it last stopped by itself. Kept on the phone; it leaves it only in a report that the reader sends. */
object CrashLog {
    private const val LONGEST = 6000
    private const val DAYS = 14L

    private fun file(context: Context) = File(context.filesDir, "last-crash.txt")

    /** Writes the next crash down, then lets Android close the app as always. */
    fun keep(context: Context) {
        val android = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { file(context).writeText(error.stackTraceToString().take(LONGEST)) }
            android?.uncaughtException(thread, error)
        }
    }

    /** The last crash of the past two weeks, or null. */
    fun last(context: Context): String? {
        val since = Instant.now().minus(DAYS, ChronoUnit.DAYS).toEpochMilli()
        val own = file(context).takeIf { it.lastModified() > since }?.let { f ->
            runCatching { f.lastModified() to f.readText() }.getOrNull()
        }
        val android = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) stopped(context)?.takeIf { it.first > since } else null
        // Android tells of the same crash a moment later than the app; its own record says more.
        val (time, text) = listOfNotNull(own, android?.takeIf { own == null || it.first > own.first + 60_000 }).maxByOrNull { it.first } ?: return null
        return "${Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDateTime().truncatedTo(ChronoUnit.MINUTES)}\n$text"
    }

    /** What Android knows about crashes outside Kotlin (the 3D engine) and about the app not answering. */
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.R)
    private fun stopped(context: Context): Pair<Long, String>? = runCatching {
        context.getSystemService(ActivityManager::class.java).getHistoricalProcessExitReasons(null, 0, 10).firstNotNullOfOrNull { e ->
            when (e.reason) {
                ApplicationExitInfo.REASON_CRASH_NATIVE -> "Native crash"
                ApplicationExitInfo.REASON_ANR -> "Not responding"
                ApplicationExitInfo.REASON_CRASH -> "Crash"
                else -> null
            }?.let { e.timestamp to listOfNotNull(it, e.description).joinToString(": ") }
        }
    }.getOrNull()
}
