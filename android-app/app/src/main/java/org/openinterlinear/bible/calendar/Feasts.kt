package org.openinterlinear.bible.calendar

import android.icu.util.HebrewCalendar
import androidx.annotation.StringRes
import java.time.DayOfWeek
import java.time.LocalDate
import org.openinterlinear.bible.R

/** A Bible passage: book number (Genesis = 1), chapter, verse and optional last verse. */
data class Passage(val book: Int, val chapter: Int, val verse: Int, val toVerse: Int? = null) {
    val verseId get() = book * 1_000_000 + chapter * 1_000 + verse
}

/** When a holy day falls. */
sealed interface Recurrence {
    /** A fixed Hebrew date, lasting [days] days. */
    data class Yearly(val month: Int, val day: Int, val days: Int = 1) : Recurrence
    /** Every seventh day (Saturday). */
    data object Weekly : Recurrence
    /** The first day of every month. */
    data object Monthly : Recurrence
}

class Feast(
    val id: String,
    @StringRes val name: Int,
    @StringRes val about: Int,
    /** Hebrew name, pointed, and its transliteration. */
    val hebrew: String,
    val translit: String,
    val recurrence: Recurrence,
    val passages: List<Passage>,
    val newTestament: List<Passage> = emptyList(),
)

private fun p(book: Int, chapter: Int, verse: Int, toVerse: Int? = null) = Passage(book, chapter, verse, toVerse)

private const val GEN = 1
private const val EXOD = 2
private const val LEV = 3
private const val NUM = 4
private const val DEUT = 5
private const val NEH = 16
private const val ESTH = 17
private const val PS = 19
private const val LUKE = 42
private const val JOHN = 43
private const val ACTS = 44
private const val ROM = 45
private const val COR1 = 46
private const val COL = 51
private const val THESS1 = 52
private const val HEB = 58
private const val MARK = 41

/**
 * The feasts of the LORD in Leviticus 23, in their order there, followed by Purim,
 * the Feast of Dedication and the new moon. Firstfruits and Weeks use the traditional
 * dates (16 Nisan and 6 Sivan); some count "the day after the Sabbath" differently.
 */
val FEASTS = listOf(
    Feast("sabbath", R.string.feast_sabbath, R.string.feast_sabbath_about, "שַׁבָּת", "Shabbat",
        Recurrence.Weekly, listOf(p(GEN, 2, 2, 3), p(EXOD, 20, 8, 11), p(LEV, 23, 3)), listOf(p(MARK, 2, 27, 28), p(HEB, 4, 9, 10))),
    Feast("passover", R.string.feast_passover, R.string.feast_passover_about, "פֶּסַח", "Pesach",
        Recurrence.Yearly(HebrewCalendar.NISAN, 14), listOf(p(EXOD, 12, 1, 14), p(LEV, 23, 5), p(DEUT, 16, 1, 8)), listOf(p(LUKE, 22, 7, 20), p(COR1, 5, 7))),
    Feast("unleavened", R.string.feast_unleavened, R.string.feast_unleavened_about, "חַג הַמַּצּוֹת", "Chag HaMatzot",
        Recurrence.Yearly(HebrewCalendar.NISAN, 15, 7), listOf(p(EXOD, 12, 15, 20), p(LEV, 23, 6, 8)), listOf(p(COR1, 5, 8))),
    Feast("firstfruits", R.string.feast_firstfruits, R.string.feast_firstfruits_about, "רֵאשִׁית קְצִירְכֶם", "Reshit Ketzirchem",
        Recurrence.Yearly(HebrewCalendar.NISAN, 16), listOf(p(LEV, 23, 9, 14)), listOf(p(COR1, 15, 20, 23))),
    Feast("weeks", R.string.feast_weeks, R.string.feast_weeks_about, "שָׁבֻעוֹת", "Shavuot",
        Recurrence.Yearly(HebrewCalendar.SIVAN, 6), listOf(p(LEV, 23, 15, 21), p(DEUT, 16, 9, 12)), listOf(p(ACTS, 2, 1, 4))),
    Feast("trumpets", R.string.feast_trumpets, R.string.feast_trumpets_about, "יוֹם תְּרוּעָה", "Yom Teruah",
        Recurrence.Yearly(HebrewCalendar.TISHRI, 1), listOf(p(LEV, 23, 23, 25), p(NUM, 29, 1, 6)), listOf(p(COR1, 15, 52), p(THESS1, 4, 16))),
    Feast("atonement", R.string.feast_atonement, R.string.feast_atonement_about, "יוֹם הַכִּפֻּרִים", "Yom HaKippurim",
        Recurrence.Yearly(HebrewCalendar.TISHRI, 10), listOf(p(LEV, 16, 29, 34), p(LEV, 23, 26, 32)), listOf(p(HEB, 9, 11, 12), p(ROM, 3, 25))),
    Feast("tabernacles", R.string.feast_tabernacles, R.string.feast_tabernacles_about, "סֻכּוֹת", "Sukkot",
        Recurrence.Yearly(HebrewCalendar.TISHRI, 15, 7), listOf(p(LEV, 23, 33, 43), p(DEUT, 16, 13, 15), p(NEH, 8, 14, 18)), listOf(p(JOHN, 7, 2), p(JOHN, 7, 37, 39))),
    Feast("eighth", R.string.feast_eighth, R.string.feast_eighth_about, "שְׁמִינִי עֲצֶרֶת", "Shemini Atzeret",
        Recurrence.Yearly(HebrewCalendar.TISHRI, 22), listOf(p(LEV, 23, 36), p(NUM, 29, 35, 38)), listOf(p(JOHN, 7, 37))),
    Feast("purim", R.string.feast_purim, R.string.feast_purim_about, "פּוּרִים", "Purim",
        Recurrence.Yearly(HebrewCalendar.ADAR, 14), listOf(p(ESTH, 9, 20, 28))),
    Feast("dedication", R.string.feast_dedication, R.string.feast_dedication_about, "חֲנֻכָּה", "Chanukah",
        Recurrence.Yearly(HebrewCalendar.KISLEV, 25, 8), emptyList(), listOf(p(JOHN, 10, 22, 23))),
    Feast("newmoon", R.string.feast_newmoon, R.string.feast_newmoon_about, "רֹאשׁ חֹדֶשׁ", "Rosh Chodesh",
        Recurrence.Monthly, listOf(p(NUM, 10, 10), p(NUM, 28, 11, 15), p(PS, 81, 3)), listOf(p(COL, 2, 16, 17))),
)

/** The next time [feast] is kept, or the current one if it is under way today. */
fun Feast.nextOccurrence(today: LocalDate): ClosedRange<LocalDate> = when (val r = recurrence) {
    Recurrence.Weekly -> {
        val sat = today.plusDays(((DayOfWeek.SATURDAY.value - today.dayOfWeek.value + 7) % 7).toLong())
        sat..sat
    }
    Recurrence.Monthly -> {
        val h = HebrewDates.of(today)
        val first = if (h.day == 1) today else {
            val (y, m) = HebrewDates.nextMonth(h.year, h.month)
            HebrewDates.toGregorian(HebrewDate(y, m, 1))
        }
        first..first
    }
    is Recurrence.Yearly -> {
        val year = HebrewDates.of(today).year
        (year - 1..year + 1)
            .map { y -> HebrewDates.toGregorian(HebrewDate(y, r.month, r.day)) }
            .map { start -> start..start.plusDays(r.days - 1L) }
            .filter { !it.endInclusive.isBefore(today) }
            .minBy { it.start }
    }
}

/** Yearly feasts (not the Sabbath or new moon) that include [date]. */
fun feastsOn(date: LocalDate): List<Feast> {
    val h = HebrewDates.of(date)
    return FEASTS.filter { f ->
        val r = f.recurrence as? Recurrence.Yearly ?: return@filter false
        // Check this Hebrew year and the last (Hanukkah runs from Kislev into Tevet).
        (h.year - 1..h.year).any { y ->
            val start = HebrewDates.toGregorian(HebrewDate(y, r.month, r.day))
            !date.isBefore(start) && date.isBefore(start.plusDays(r.days.toLong()))
        }
    }
}
