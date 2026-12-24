package org.openinterlinear.bible.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.openinterlinear.bible.notify.Reminders

/** Highlight colours; stored by name so the palette can change without losing marks. */
enum class Highlight { YELLOW, GREEN, BLUE, PINK, ORANGE }

/** What the reader has added to one verse: a bookmark, a highlight and/or a note. */
data class Mark(
    val verseId: Int,
    val bookmarked: Boolean = false,
    val highlight: Highlight? = null,
    val note: String? = null,
    /** Last change, epoch milliseconds; the Saved list shows the newest first. */
    val updated: Long = 0,
) {
    val isEmpty get() = !bookmarked && highlight == null && note.isNullOrBlank()
}

/** The reading plan being followed, the day it started, and the optional daily reminder. */
data class PlanState(
    val planId: String? = null,
    val start: LocalDate? = null,
    val reminder: Boolean = false,
    /** Minutes after midnight, local time. */
    val reminderAt: Int = 7 * 60,
    /** Days (1-based) marked as read. */
    val done: Set<Int> = emptySet(),
)

/**
 * The reader's own data, in a read-write user.db apart from the bundled (read-only)
 * Bible databases, so app updates never touch it. Everything stays on the phone.
 */
class UserStore(context: Context) {
    private val appContext = context.applicationContext
    private val helper = Helper(context.applicationContext)
    private val prefs = context.applicationContext.getSharedPreferences("plan", Context.MODE_PRIVATE)
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _marks = MutableStateFlow<Map<Int, Mark>>(emptyMap())
    /** Every marked verse, by verse id. Loaded in the background at start. */
    val marks: StateFlow<Map<Int, Mark>> = _marks.asStateFlow()

    private val _plan = MutableStateFlow(PlanState())
    val plan: StateFlow<PlanState> = _plan.asStateFlow()

    init {
        io.launch {
            _marks.value = loadMarks()
            _plan.value = loadPlan()
        }
    }

    fun toggleBookmark(verseId: Int) = edit(verseId) { it.copy(bookmarked = !it.bookmarked) }
    fun setHighlight(verseId: Int, highlight: Highlight?) = edit(verseId) { it.copy(highlight = highlight) }
    fun setNote(verseId: Int, note: String?) = edit(verseId) { it.copy(note = note?.trim()?.ifEmpty { null }) }
    fun clear(verseId: Int) = edit(verseId) { Mark(verseId) }
    /** Puts back a mark exactly as it was (undo). */
    fun restore(mark: Mark) = edit(mark.verseId) { mark }

    private fun edit(verseId: Int, change: (Mark) -> Mark) {
        val updated = change(_marks.value[verseId] ?: Mark(verseId)).copy(updated = System.currentTimeMillis())
        _marks.value = if (updated.isEmpty) _marks.value - verseId else _marks.value + (verseId to updated)
        io.launch {
            val db = helper.writableDatabase
            if (updated.isEmpty) {
                db.delete("mark", "verse_id = ?", arrayOf(verseId.toString()))
            } else {
                db.insertWithOnConflict("mark", null, ContentValues().apply {
                    put("verse_id", verseId)
                    put("bookmarked", if (updated.bookmarked) 1 else 0)
                    put("highlight", updated.highlight?.name)
                    put("note", updated.note)
                    put("updated", updated.updated)
                }, SQLiteDatabase.CONFLICT_REPLACE)
            }
        }
    }

    private fun loadMarks(): Map<Int, Mark> =
        helper.readableDatabase.rawQuery("SELECT verse_id, bookmarked, highlight, note, updated FROM mark", null).use { c ->
            buildMap {
                while (c.moveToNext()) {
                    val id = c.getInt(0)
                    put(id, Mark(
                        verseId = id,
                        bookmarked = c.getInt(1) == 1,
                        highlight = c.getString(2)?.let { name -> Highlight.entries.firstOrNull { it.name == name } },
                        note = c.getString(3),
                        updated = c.getLong(4),
                    ))
                }
            }
        }

    // ------------------------------------------------------------ reading plan

    fun startPlan(planId: String, start: LocalDate = LocalDate.now()) {
        _plan.value = _plan.value.copy(planId = planId, start = start, done = emptySet())
        prefs.edit().putString("planId", planId).putLong("start", start.toEpochDay()).apply()
        io.launch { helper.writableDatabase.delete("plan_day", null, null) }
    }

    /** Moves the plan's dates; the days marked read stay marked. */
    fun movePlan(start: LocalDate) {
        _plan.value = _plan.value.copy(start = start)
        prefs.edit().putLong("start", start.toEpochDay()).apply()
    }

    fun stopPlan() {
        _plan.value = _plan.value.copy(planId = null, start = null, done = emptySet(), reminder = false)
        prefs.edit().remove("planId").remove("start").putBoolean("reminder", false).apply()
        Reminders.cancel(appContext)
        io.launch { helper.writableDatabase.delete("plan_day", null, null) }
    }

    fun setDayDone(day: Int, done: Boolean) {
        val p = _plan.value
        _plan.value = p.copy(done = if (done) p.done + day else p.done - day)
        io.launch {
            val db = helper.writableDatabase
            if (done) {
                db.insertWithOnConflict("plan_day", null, ContentValues().apply {
                    put("day", day)
                    put("done_at", System.currentTimeMillis())
                }, SQLiteDatabase.CONFLICT_REPLACE)
            } else {
                db.delete("plan_day", "day = ?", arrayOf(day.toString()))
            }
        }
    }

    fun setReminder(enabled: Boolean, at: Int = _plan.value.reminderAt) {
        _plan.value = _plan.value.copy(reminder = enabled, reminderAt = at)
        prefs.edit().putBoolean("reminder", enabled).putInt("reminderAt", at).apply()
        if (enabled) Reminders.schedule(appContext, at) else Reminders.cancel(appContext)
    }

    private fun loadPlan(): PlanState {
        val done = helper.readableDatabase.rawQuery("SELECT day FROM plan_day", null).use { c ->
            buildSet { while (c.moveToNext()) add(c.getInt(0)) }
        }
        val start = prefs.getLong("start", Long.MIN_VALUE)
        return PlanState(
            planId = prefs.getString("planId", null),
            start = if (start == Long.MIN_VALUE) null else LocalDate.ofEpochDay(start),
            reminder = prefs.getBoolean("reminder", false),
            reminderAt = prefs.getInt("reminderAt", 7 * 60),
            done = done,
        )
    }

    private class Helper(context: Context) : SQLiteOpenHelper(context, "user.db", null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL("""
                CREATE TABLE mark (
                  verse_id INTEGER PRIMARY KEY NOT NULL,
                  bookmarked INTEGER NOT NULL DEFAULT 0,
                  highlight TEXT,
                  note TEXT,
                  updated INTEGER NOT NULL)
            """.trimIndent())
            db.execSQL("CREATE TABLE plan_day (day INTEGER PRIMARY KEY NOT NULL, done_at INTEGER NOT NULL)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }
}
