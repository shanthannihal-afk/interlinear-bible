package org.openinterlinear.bible.data

import androidx.annotation.StringRes
import org.openinterlinear.bible.R

/**
 * The traditional groups of books, used to organise the Bible tab. Book ids are the
 * Protestant order used throughout the data (1 = Genesis … 66 = Revelation).
 */
enum class BookSection(val testament: String, val books: IntRange, @StringRes val label: Int) {
    LAW("OT", 1..5, R.string.section_law),
    HISTORY("OT", 6..17, R.string.section_history),
    WISDOM("OT", 18..22, R.string.section_wisdom),
    MAJOR_PROPHETS("OT", 23..27, R.string.section_major_prophets),
    MINOR_PROPHETS("OT", 28..39, R.string.section_minor_prophets),
    GOSPELS("NT", 40..43, R.string.section_gospels),
    ACTS("NT", 44..44, R.string.section_acts),
    PAUL("NT", 45..57, R.string.section_paul),
    GENERAL_LETTERS("NT", 58..65, R.string.section_general_letters),
    PROPHECY("NT", 66..66, R.string.section_prophecy),
    ;

    companion object {
        fun of(book: Int) = entries.first { book in it.books }
    }
}
