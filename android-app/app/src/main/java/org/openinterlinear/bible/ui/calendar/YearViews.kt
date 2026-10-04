package org.openinterlinear.bible.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.openinterlinear.bible.R
import org.openinterlinear.bible.calendar.FEASTS
import org.openinterlinear.bible.calendar.HebrewDate
import org.openinterlinear.bible.calendar.HebrewDates
import org.openinterlinear.bible.calendar.Passage
import org.openinterlinear.bible.calendar.Recurrence
import org.openinterlinear.bible.data.Book

private val SABBATH_YEAR_PASSAGES = listOf(Passage(3, 25, 1, 7), Passage(5, 15, 1, 2))

/** The Hebrew year: its length, its place in the 19-year cycle, and the Sabbath year. */
@Composable
fun YearCard(year: Int, books: List<Book>, locale: Locale, onOpenVerse: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val leap = HebrewDates.isLeapYear(year)
    val days = remember(year) { HebrewDates.yearLength(year) }
    OutlinedCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.calendar_year_heading, year),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(if (leap) R.string.calendar_year_leap else R.string.calendar_year_common, days),
                style = MaterialTheme.typography.bodyMedium,
            )
            // Civil years the Hebrew year spans (Tishri to Elul), e.g. "2026–2027".
            val start = HebrewDates.toGregorian(HebrewDate(year, android.icu.util.HebrewCalendar.TISHRI, 1))
            Text("${start.year}–${start.year + 1}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)

            Text(
                stringResource(R.string.calendar_cycle_position, HebrewDates.cycleYear(year)),
                Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.labelLarge,
            )
            CycleDots(year)
            Text(stringResource(R.string.calendar_leap_years_legend), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            Text(stringResource(R.string.calendar_cycle_about), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium)

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text(stringResource(R.string.calendar_sabbath_year_title), style = MaterialTheme.typography.labelLarge)
            if (HebrewDates.isSabbathYear(year)) {
                Text(stringResource(R.string.calendar_this_sabbath_year), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            } else {
                val next = HebrewDates.nextSabbathYear(year)
                val from = HebrewDates.toGregorian(HebrewDate(next, android.icu.util.HebrewCalendar.TISHRI, 1)).year
                Text(stringResource(R.string.calendar_sabbath_year_next, next, "$from–${from + 1}"), style = MaterialTheme.typography.bodyMedium)
            }
            Text(stringResource(R.string.calendar_sabbath_year_about), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            PassageChips(SABBATH_YEAR_PASSAGES, books, onOpenVerse)
        }
    }
}

/** The 19 years of the cycle; leap years filled, this year outlined. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CycleDots(year: Int) {
    val colors = MaterialTheme.colorScheme
    val current = HebrewDates.cycleYear(year)
    FlowRow(
        Modifier.padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (n in 1..19) {
            val leap = n in HebrewDates.LEAP_CYCLE_YEARS
            Box(
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (leap) colors.tertiaryContainer else colors.surfaceContainerHigh)
                    .then(if (n == current) Modifier.border(2.dp, colors.primary, CircleShape) else Modifier)
                    .semantics { selected = n == current },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$n",
                    fontSize = 11.sp,
                    fontWeight = if (n == current) FontWeight.Bold else FontWeight.Normal,
                    color = if (leap) colors.onTertiaryContainer else colors.onSurfaceVariant,
                )
            }
        }
    }
}

/** Every month of a Hebrew year, with its dates and feasts; the year can be changed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthPickerSheet(
    year: Int,
    month: Int,
    today: HebrewDate,
    locale: Locale,
    onPick: (year: Int, month: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var shownYear by remember { mutableIntStateOf(year) }
    val colors = MaterialTheme.colorScheme
    val short = DateTimeFormatter.ofPattern("d MMM", locale)
    val withYear = DateTimeFormatter.ofPattern("d MMM yyyy", locale)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Text(
                stringResource(R.string.calendar_choose_month),
                Modifier.padding(horizontal = 24.dp),
                style = MaterialTheme.typography.titleLarge,
            )
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { shownYear-- }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.calendar_previous_year))
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.calendar_year_heading, shownYear), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(
                            if (HebrewDates.isLeapYear(shownYear)) R.string.calendar_year_leap else R.string.calendar_year_common,
                            HebrewDates.yearLength(shownYear),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { shownYear++ }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.calendar_next_year))
                }
            }
            for (m in HebrewDates.months(shownYear)) {
                val first = HebrewDate(shownYear, m, 1)
                val start = HebrewDates.toGregorian(first)
                val end = start.plusDays(HebrewDates.monthLength(shownYear, m) - 1L)
                val feasts = FEASTS.filter { (it.recurrence as? Recurrence.Yearly)?.month == m }.map { stringResource(it.name) }
                val isShown = shownYear == year && m == month
                val isToday = shownYear == today.year && m == today.month
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onPick(shownYear, m) }
                        .background(if (isShown) colors.secondaryContainer else colors.surface)
                        .semantics { selected = isShown }
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${first.biblicalMonth}",
                        Modifier.size(32.dp).padding(top = 4.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primary,
                    )
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                monthName(first),
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                            )
                            Text(hebrewMonthName(first), style = MaterialTheme.typography.titleSmall, color = colors.onSurfaceVariant)
                        }
                        Text(
                            "${start.format(short)} – ${end.format(withYear)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                        if (feasts.isNotEmpty()) {
                            Text(feasts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = colors.tertiary)
                        }
                    }
                }
            }
        }
    }
}
