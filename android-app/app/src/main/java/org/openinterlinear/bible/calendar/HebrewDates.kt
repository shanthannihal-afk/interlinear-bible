package org.openinterlinear.bible.calendar

import android.icu.text.DateFormat
import android.icu.util.Calendar
import android.icu.util.HebrewCalendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import java.time.LocalDate

/**
 * A day of the Hebrew calendar, the fixed (calculated) calendar in use today.
 * [month] is ICU's index, starting the civil year at Tishri: TISHRI = 0, HESHVAN = 1,
 * KISLEV = 2, TEVET = 3, SHEVAT = 4, ADAR_1 = 5 (leap years only), ADAR = 6 (Adar II in
 * leap years), NISAN = 7 … ELUL = 12.
 */
data class HebrewDate(val year: Int, val month: Int, val day: Int) {
    val isLeapYear get() = HebrewDates.isLeapYear(year)

    /**
     * The month as the Bible counts it, from Nisan ("the seventh month" is Tishri).
     * In a leap year Adar I is the 12th month and Adar II the 13th.
     */
    val biblicalMonth: Int
        get() = when (month) {
            in HebrewCalendar.NISAN..HebrewCalendar.ELUL -> month - HebrewCalendar.NISAN + 1
            HebrewCalendar.ADAR -> if (isLeapYear) 13 else 12
            else -> month + 7 // Tishri 7 … Shevat 11, Adar I 12
        }
}

object HebrewDates {
    // Julian day number of 1970-01-01, to convert java.time days without time zones.
    private const val EPOCH_JULIAN_DAY = 2_440_588L

    private fun calendar() = HebrewCalendar(TimeZone.GMT_ZONE)

    fun isLeapYear(year: Int) = (7 * year + 1) % 19 < 7

    /** Position in the 19-year (Metonic) cycle, 1–19; years 3, 6, 8, 11, 14, 17 and 19 are leap years. */
    fun cycleYear(year: Int) = (year - 1) % 19 + 1

    val LEAP_CYCLE_YEARS = setOf(3, 6, 8, 11, 14, 17, 19)

    /** Every seventh year is a Sabbath year (Leviticus 25:1–7), counted as kept in Israel today (5782, 5789, …). */
    fun isSabbathYear(year: Int) = year % 7 == 0

    fun nextSabbathYear(year: Int) = year + (7 - year % 7) % 7

    /** 353–355 days in a common year, 383–385 in a leap year. */
    fun yearLength(year: Int): Int =
        (toGregorian(HebrewDate(year + 1, HebrewCalendar.TISHRI, 1)).toEpochDay() -
            toGregorian(HebrewDate(year, HebrewCalendar.TISHRI, 1)).toEpochDay()).toInt()

    /** The year's months in calendar order, Tishri to Elul (ICU indices; Adar I only in leap years). */
    fun months(year: Int): List<Int> =
        (HebrewCalendar.TISHRI..HebrewCalendar.ELUL).filter { it != HebrewCalendar.ADAR_1 || isLeapYear(year) }

    fun of(date: LocalDate): HebrewDate {
        val c = calendar()
        c.set(Calendar.JULIAN_DAY, (date.toEpochDay() + EPOCH_JULIAN_DAY).toInt())
        return HebrewDate(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
    }

    fun toGregorian(date: HebrewDate): LocalDate {
        val c = calendar()
        c.clear()
        c.set(date.year, date.month, date.day)
        return LocalDate.ofEpochDay(c.get(Calendar.JULIAN_DAY) - EPOCH_JULIAN_DAY)
    }

    fun monthLength(year: Int, month: Int): Int {
        val c = calendar()
        c.clear()
        c.set(year, month, 1)
        return c.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** The next month; Adar I exists only in leap years. */
    fun nextMonth(year: Int, month: Int): Pair<Int, Int> = when {
        month == HebrewCalendar.ELUL -> year + 1 to HebrewCalendar.TISHRI
        month == HebrewCalendar.SHEVAT && !isLeapYear(year) -> year to HebrewCalendar.ADAR
        else -> year to month + 1
    }

    fun previousMonth(year: Int, month: Int): Pair<Int, Int> = when {
        month == HebrewCalendar.TISHRI -> year - 1 to HebrewCalendar.ELUL
        month == HebrewCalendar.ADAR && !isLeapYear(year) -> year to HebrewCalendar.SHEVAT
        else -> year to month - 1
    }

    /** The date in Hebrew with Hebrew numerals, e.g. "כ״ג בתשרי תשפ״ז". */
    fun hebrewText(date: HebrewDate): String {
        val c = calendar()
        c.clear()
        c.set(date.year, date.month, date.day)
        val format = DateFormat.getDateInstance(c, DateFormat.LONG, ULocale("he@calendar=hebrew"))
        format.timeZone = TimeZone.GMT_ZONE
        return format.format(c.time)
    }
}
