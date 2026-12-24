package org.openinterlinear.bible.data

import androidx.annotation.StringRes
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import org.openinterlinear.bible.R

/** A reading plan: some books read in order, the chapters spread evenly over [days]. */
enum class ReadingPlan(val id: String, @StringRes val title: Int, @StringRes val about: Int, val books: IntRange, val days: Int) {
    GOSPELS(id = "gospels30", title = R.string.plan_gospels, about = R.string.plan_gospels_about, books = 40..43, days = 30),
    NEW_TESTAMENT(id = "nt90", title = R.string.plan_nt, about = R.string.plan_nt_about, books = 40..66, days = 90),
    PSALMS_PROVERBS(id = "wisdom60", title = R.string.plan_wisdom, about = R.string.plan_wisdom_about, books = 19..20, days = 60),
    WHOLE_BIBLE(id = "bible365", title = R.string.plan_bible, about = R.string.plan_bible_about, books = 1..66, days = 365);

    val chapters: Int get() = books.sumOf { CHAPTERS[it - 1] }

    /** The chapters for each day (index 0 = day 1). */
    val schedule: List<List<Position>> by lazy {
        val all = books.flatMap { b -> (1..CHAPTERS[b - 1]).map { Position(b, it) } }
        List(days) { d -> all.subList(d * all.size / days, (d + 1) * all.size / days) }
    }

    companion object {
        fun byId(id: String?) = entries.firstOrNull { it.id == id }

        /** Chapters per book, Genesis to Revelation, as numbered in English Bibles. */
        val CHAPTERS = intArrayOf(
            50, 40, 27, 36, 34, 24, 21, 4, 31, 24, 22, 25, 29, 36, 10, 13, 10, 42, 150, 31, 12, 8, 66, 52, 5, 48, 12,
            14, 3, 9, 1, 4, 7, 3, 3, 3, 2, 14, 4,
            28, 16, 24, 21, 28, 16, 16, 13, 6, 6, 4, 4, 5, 3, 6, 4, 3, 1, 13, 5, 5, 3, 5, 1, 1, 1, 22,
        )
    }
}

/** Which day of the plan today is (1-based; may run past the end), or null before it starts. */
fun PlanState.today(now: LocalDate = LocalDate.now()): Int? =
    start?.let { ChronoUnit.DAYS.between(it, now).toInt() + 1 }?.takeIf { it >= 1 }

/** Days up to today that are not marked read. */
fun PlanState.behind(plan: ReadingPlan, now: LocalDate = LocalDate.now()): Int {
    val today = (today(now) ?: return 0).coerceAtMost(plan.days)
    return (1 until today).count { it !in done }
}

/** The first day not marked read, or null when the whole plan is. */
fun PlanState.firstUnread(plan: ReadingPlan): Int? = (1..plan.days).firstOrNull { it !in done }

/** The start that makes [day] today's reading, for a reader who fell behind and wants to go on from there. */
fun startFor(day: Int, now: LocalDate = LocalDate.now()): LocalDate = now.minusDays(day - 1L)

/** "Matthew 1–3", "Mark 16; Luke 1" for a day's chapters, with book names in the reader's language. */
fun readingLabel(chapters: List<Position>, books: List<Book>): String =
    chapters.groupBy { it.book }.entries.joinToString("; ") { (book, list) ->
        val name = books.getOrNull(book - 1)?.name ?: "$book"
        val first = list.first().chapter
        val last = list.last().chapter
        if (first == last) "$name $first" else "$name $first–$last"
    }
