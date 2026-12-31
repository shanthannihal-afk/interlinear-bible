package org.openinterlinear.bible.ui.calendar

import org.openinterlinear.bible.ui.rememberToday
import android.icu.util.HebrewCalendar
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.ui.feastLook
import org.openinterlinear.bible.ui.seasonScene
import org.openinterlinear.bible.ui.guide.BANNER
import org.openinterlinear.bible.ui.theme.EmblemTile
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.Scene
import org.openinterlinear.bible.ui.theme.SceneCard
import org.openinterlinear.bible.ui.theme.TintCard
import org.openinterlinear.bible.ui.theme.onScene
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.CodexTopBar
import org.openinterlinear.bible.ui.theme.languageAccent
import org.openinterlinear.bible.calendar.FEASTS
import org.openinterlinear.bible.calendar.Feast
import org.openinterlinear.bible.calendar.HebrewDate
import org.openinterlinear.bible.calendar.HebrewDates
import org.openinterlinear.bible.calendar.Passage
import org.openinterlinear.bible.calendar.Recurrence
import org.openinterlinear.bible.calendar.feastsOn
import org.openinterlinear.bible.calendar.nextOccurrence
import org.openinterlinear.bible.data.Book
import org.openinterlinear.bible.ui.theme.SectionTitle
import org.openinterlinear.bible.ui.uiLanguage
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.barScroll

/** Month names in Hebrew script, by ICU month index (Adar II for a leap year's ADAR is separate). */
private val HEBREW_MONTHS = listOf(
    "תִּשְׁרֵי", "חֶשְׁוָן", "כִּסְלֵו", "טֵבֵת", "שְׁבָט", "אֲדָר א׳", "אֲדָר",
    "נִיסָן", "אִיָּר", "סִיוָן", "תַּמּוּז", "אָב", "אֱלוּל",
)
private const val HEBREW_ADAR_2 = "אֲדָר ב׳"

private val MONTH_NAMES = listOf(
    R.string.month_tishri, R.string.month_cheshvan, R.string.month_kislev, R.string.month_tevet, R.string.month_shevat,
    R.string.month_adar1, R.string.month_adar, R.string.month_nisan, R.string.month_iyar, R.string.month_sivan,
    R.string.month_tammuz, R.string.month_av, R.string.month_elul,
)

/** Where each month is named in the Bible (Tammuz and Av only by number). */
private val MONTH_PASSAGES = mapOf(
    HebrewCalendar.NISAN to listOf(Passage(2, 13, 4), Passage(16, 2, 1), Passage(17, 3, 7)),
    HebrewCalendar.IYAR to listOf(Passage(11, 6, 1)),
    HebrewCalendar.SIVAN to listOf(Passage(17, 8, 9)),
    HebrewCalendar.TAMUZ to listOf(Passage(24, 39, 2)),
    HebrewCalendar.AV to listOf(Passage(12, 25, 8)),
    HebrewCalendar.ELUL to listOf(Passage(16, 6, 15)),
    HebrewCalendar.TISHRI to listOf(Passage(11, 8, 2)),
    HebrewCalendar.HESHVAN to listOf(Passage(11, 6, 38)),
    HebrewCalendar.KISLEV to listOf(Passage(16, 1, 1), Passage(38, 7, 1)),
    HebrewCalendar.TEVET to listOf(Passage(17, 2, 16)),
    HebrewCalendar.SHEVAT to listOf(Passage(38, 1, 7)),
    HebrewCalendar.ADAR_1 to listOf(Passage(17, 3, 7), Passage(15, 6, 15)),
    HebrewCalendar.ADAR to listOf(Passage(17, 3, 7), Passage(15, 6, 15)),
)

/** What a month was like in the land: its season, the farm work and the feasts, with the verses. */
internal class MonthLife(@StringRes val season: Int, @StringRes val text: Int, val passages: List<Passage>)

internal val MONTH_LIFE = mapOf(
    HebrewCalendar.NISAN to MonthLife(R.string.month_season_nisan, R.string.month_life_nisan,
        listOf(Passage(2, 12, 2), Passage(3, 23, 10, 11), Passage(6, 2, 6), Passage(10, 11, 1))),
    HebrewCalendar.IYAR to MonthLife(R.string.month_season_iyar, R.string.month_life_iyar,
        listOf(Passage(8, 2, 23), Passage(4, 9, 10, 11), Passage(11, 6, 1))),
    HebrewCalendar.SIVAN to MonthLife(R.string.month_season_sivan, R.string.month_life_sivan,
        listOf(Passage(2, 34, 22), Passage(3, 23, 17), Passage(8, 3, 2), Passage(44, 2, 1))),
    HebrewCalendar.TAMUZ to MonthLife(R.string.month_season_tammuz, R.string.month_life_tammuz,
        listOf(Passage(4, 13, 20), Passage(22, 2, 15), Passage(24, 39, 2))),
    HebrewCalendar.AV to MonthLife(R.string.month_season_av, R.string.month_life_av,
        listOf(Passage(12, 25, 8, 9), Passage(16, 13, 15))),
    HebrewCalendar.ELUL to MonthLife(R.string.month_season_elul, R.string.month_life_elul,
        listOf(Passage(30, 8, 1, 2), Passage(33, 7, 1), Passage(16, 6, 15))),
    HebrewCalendar.TISHRI to MonthLife(R.string.month_season_tishri, R.string.month_life_tishri,
        listOf(Passage(3, 23, 24), Passage(3, 23, 27), Passage(5, 16, 13, 14), Passage(11, 8, 2))),
    HebrewCalendar.HESHVAN to MonthLife(R.string.month_season_cheshvan, R.string.month_life_cheshvan,
        listOf(Passage(5, 11, 14), Passage(5, 24, 20), Passage(20, 20, 4), Passage(11, 6, 38))),
    HebrewCalendar.KISLEV to MonthLife(R.string.month_season_kislev, R.string.month_life_kislev,
        listOf(Passage(24, 36, 22), Passage(15, 10, 9), Passage(43, 10, 22, 23))),
    HebrewCalendar.TEVET to MonthLife(R.string.month_season_tevet, R.string.month_life_tevet,
        listOf(Passage(19, 147, 16), Passage(17, 2, 16), Passage(12, 25, 1))),
    HebrewCalendar.SHEVAT to MonthLife(R.string.month_season_shevat, R.string.month_life_shevat,
        listOf(Passage(24, 1, 11, 12), Passage(38, 1, 7))),
    HebrewCalendar.ADAR_1 to MonthLife(R.string.month_season_adar1, R.string.month_life_adar1, emptyList()),
    HebrewCalendar.ADAR to MonthLife(R.string.month_season_adar, R.string.month_life_adar,
        listOf(Passage(22, 2, 11, 12), Passage(17, 9, 21, 22), Passage(15, 6, 15))),
)

@Composable
internal fun monthName(date: HebrewDate): String = stringResource(
    if (date.month == HebrewCalendar.ADAR && date.isLeapYear) R.string.month_adar2 else MONTH_NAMES[date.month],
)

/** The pattern for a day and its month in the order that [locale] has them, such as "Dec 31" or "31 dic". */
internal fun shortDate(locale: Locale, parts: String = "dMMM"): DateTimeFormatter =
    DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, parts), locale)

internal fun hebrewMonthName(date: HebrewDate) =
    if (date.month == HebrewCalendar.ADAR && date.isLeapYear) HEBREW_ADAR_2 else HEBREW_MONTHS[date.month]

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(container: AppContainer, onBack: () -> Unit, onOpenVerse: (Int) -> Unit) {
    val lang = uiLanguage()
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val books by produceState(emptyList<Book>(), lang) { value = container.repository.books(lang) }
    val today = rememberToday()
    val todayHebrew = remember(today) { HebrewDates.of(today) }
    // The month on show, as (Hebrew year, ICU month).
    var shownYear by rememberSaveable { mutableStateOf(todayHebrew.year) }
    var shownMonth by rememberSaveable { mutableStateOf(todayHebrew.month) }
    var selected by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val feasts = remember(today) { FEASTS.map { it to it.nextOccurrence(today) }.sortedBy { it.second.start } }

    if (picking) {
        MonthPickerSheet(
            year = shownYear,
            month = shownMonth,
            today = todayHebrew,
            locale = locale,
            onPick = { y, m -> shownYear = y; shownMonth = m; picking = false },
            onDismiss = { picking = false },
        )
    }

    val bar = rememberBarScroll()
    PageScaffold(Modifier.barScroll(bar), topBar = { CodexTopBar(stringResource(R.string.calendar_title), onBack, scroll = bar) }) { padding ->
        LazyColumn(contentPadding = padding) {
            item { TodayCard(today, todayHebrew, feasts.firstOrNull { it.first.recurrence is Recurrence.Yearly }, locale) }
            item {
                MonthView(
                    year = shownYear, month = shownMonth, today = today, selected = LocalDate.ofEpochDay(selected), locale = locale, books = books,
                    onPrevious = { HebrewDates.previousMonth(shownYear, shownMonth).let { (y, m) -> shownYear = y; shownMonth = m } },
                    onNext = { HebrewDates.nextMonth(shownYear, shownMonth).let { (y, m) -> shownYear = y; shownMonth = m } },
                    onToday = { shownYear = todayHebrew.year; shownMonth = todayHebrew.month; selected = today.toEpochDay() },
                    onSelect = { selected = it.toEpochDay() },
                    onPickMonth = { picking = true },
                    onOpenVerse = onOpenVerse,
                )
            }
            item { YearCard(shownYear, books, locale, onOpenVerse) }
            item {
                SectionTitle(stringResource(R.string.calendar_feasts), Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp))
            }
            items(feasts, key = { it.first.id }) { (feast, next) -> FeastCard(feast, next, today, locale, books, onOpenVerse) }
            item {
                Text(
                    stringResource(R.string.calendar_note),
                    Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TodayCard(today: LocalDate, hebrew: HebrewDate, next: Pair<Feast, ClosedRange<LocalDate>>?, locale: Locale) {
    SceneCard(Scene.CALENDAR, Modifier.padding(16.dp), picture = BANNER) {
        Text(stringResource(R.string.calendar_today), Modifier.semantics { heading() }, style = MaterialTheme.typography.labelLarge,
            color = onScene(Codex.colors.rubric))
        Text(HebrewDates.hebrewText(hebrew), style = MaterialTheme.typography.headlineMedium, color = onScene(languageAccent(true)))
        Text("${hebrew.day} ${monthName(hebrew)} ${hebrew.year}", style = MaterialTheme.typography.titleMedium)
        Text(
            today.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)),
            style = MaterialTheme.typography.bodyMedium,
        )
        next?.let { (feast, range) ->
            val days = ChronoUnit.DAYS.between(today, range.start).toInt()
            val whenText = if (days <= 0) stringResource(R.string.calendar_today) else pluralStringResource(R.plurals.calendar_in_days, days, days)
            Text(
                stringResource(R.string.calendar_next, "${stringResource(feast.name)} · $whenText"),
                Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthView(
    year: Int,
    month: Int,
    today: LocalDate,
    selected: LocalDate,
    locale: Locale,
    books: List<Book>,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onSelect: (LocalDate) -> Unit,
    onPickMonth: () -> Unit,
    onOpenVerse: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val first = HebrewDate(year, month, 1)
    val firstDay = HebrewDates.toGregorian(first)
    val length = HebrewDates.monthLength(year, month)
    val days = (0 until length).map { firstDay.plusDays(it.toLong()) }
    val feastDays = remember(year, month) { days.associateWith { feastsOn(it) } }
    val dayLabel = shortDate(locale)

    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.calendar_previous_month))
            }
            // Tapping the month opens the month and year picker.
            Column(
                Modifier.weight(1f).clip(MaterialTheme.shapes.medium).clickable(onClick = onPickMonth).padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${monthName(first)} ${year}", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                    Icon(Icons.Default.ArrowDropDown, contentDescription = stringResource(R.string.calendar_choose_month))
                }
                Text(hebrewMonthName(first), style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant)
                Text(
                    stringResource(R.string.calendar_month_number, first.biblicalMonth),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            IconButton(onClick = onNext) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.calendar_next_month))
            }
        }
        if (first.isLeapYear && (month == HebrewCalendar.ADAR_1 || month == HebrewCalendar.ADAR)) {
            Text(stringResource(R.string.calendar_leap_year), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        MONTH_PASSAGES[month]?.let { passages ->
            Text(stringResource(R.string.calendar_in_bible), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelMedium)
            PassageChips(passages, books, onOpenVerse)
        }

        // Week rows, Sunday (the first day) to the Sabbath.
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            for (d in listOf(DayOfWeek.SUNDAY) + DayOfWeek.entries.filter { it != DayOfWeek.SUNDAY }) {
                Text(
                    d.getDisplayName(TextStyle.SHORT, locale),
                    Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (d == DayOfWeek.SATURDAY) colors.primary else colors.onSurfaceVariant,
                )
            }
        }
        val lead = firstDay.dayOfWeek.value % 7 // Sunday = 0
        val cells: List<LocalDate?> = List(lead) { null } + days
        for (week in cells.chunked(7)) {
            Row(Modifier.fillMaxWidth()) {
                for (i in 0 until 7) {
                    val date = week.getOrNull(i)
                    Box(Modifier.weight(1f).aspectRatio(0.9f).padding(2.dp)) {
                        if (date != null) {
                            DayCell(
                                hebrewDay = days.indexOf(date) + 1,
                                label = date.format(dayLabel),
                                isSabbath = date.dayOfWeek == DayOfWeek.SATURDAY,
                                isFeast = feastDays[date].orEmpty().isNotEmpty(),
                                isNewMoon = days.indexOf(date) == 0,
                                isToday = date == today,
                                isSelected = date == selected,
                                onClick = { onSelect(date) },
                            )
                        }
                    }
                }
            }
        }

        // What the selected day is.
        if (selected in days) {
            val names = buildList {
                addAll(feastDays[selected].orEmpty().map { stringResource(it.name) })
                if (selected.dayOfWeek == DayOfWeek.SATURDAY) add(stringResource(R.string.feast_sabbath))
                if (selected == firstDay) add(stringResource(R.string.feast_newmoon))
            }
            val h = HebrewDates.of(selected)
            Text(
                listOf("${h.day} ${monthName(h)}", selected.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)))
                    .plus(names).joinToString(" · "),
                Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (year != HebrewDates.of(today).year || month != HebrewDates.of(today).month) {
            TextButton(onClick = onToday) { Text(stringResource(R.string.calendar_back_today)) }
        }

        // Season, weather, farm work and feasts in this month.
        MONTH_LIFE[month]?.let { life ->
            SceneCard(
                seasonScene(month),
                Modifier.padding(top = 12.dp),
                picture = 112.dp,
                below = {
                    Text(stringResource(life.text), style = MaterialTheme.typography.bodyMedium)
                    if (life.passages.isNotEmpty()) PassageChips(life.passages, books, onOpenVerse)
                    Text(stringResource(R.string.calendar_life_note), Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                },
            ) {
                Text(stringResource(R.string.calendar_life), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(life.season), Modifier.padding(top = 2.dp), style = MaterialTheme.typography.labelLarge,
                    color = onScene(Codex.colors.rubric))
            }
        }
    }
}

@Composable
private fun DayCell(
    hebrewDay: Int,
    label: String,
    isSabbath: Boolean,
    isFeast: Boolean,
    isNewMoon: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val background = when {
        isFeast -> colors.tertiaryContainer
        isSabbath -> colors.secondaryContainer.copy(alpha = 0.6f)
        else -> colors.surfaceContainerLow
    }
    Column(
        Modifier
            .fillMaxWidth()
            .aspectRatio(0.9f)
            .clip(MaterialTheme.shapes.small)
            .background(background)
            .then(
                when {
                    isSelected -> Modifier.border(BorderStroke(2.dp, colors.primary), MaterialTheme.shapes.small)
                    isToday -> Modifier.border(BorderStroke(1.dp, colors.primary), MaterialTheme.shapes.small)
                    else -> Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            hebrewDay.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = if (isFeast) colors.onTertiaryContainer else colors.onSurface,
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1)
        if (isNewMoon) Box(Modifier.padding(top = 2.dp).size(5.dp).clip(CircleShape).background(colors.primary))
    }
}

@Composable
private fun FeastCard(
    feast: Feast,
    next: ClosedRange<LocalDate>,
    today: LocalDate,
    locale: Locale,
    books: List<Book>,
    onOpenVerse: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    val look = feastLook(feast.id)
    TintCard(look.color, Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        Column {
            val name = stringResource(feast.name)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EmblemTile(look)
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    if (!name.startsWith(feast.translit, ignoreCase = true)) {
                        Text(feast.translit, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
                Text(feast.hebrew, style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant)
            }

            val r = feast.recurrence
            val days = ChronoUnit.DAYS.between(today, next.start).toInt()
            val whenText = if (days <= 0) stringResource(R.string.calendar_today) else pluralStringResource(R.plurals.calendar_in_days, days, days)
            val dates = if (next.start == next.endInclusive) next.start.format(dateFormat)
            else "${next.start.format(dateFormat)} – ${next.endInclusive.format(dateFormat)}"
            Text(
                stringResource(R.string.calendar_next, "$dates ($whenText)"),
                Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            when (r) {
                Recurrence.Weekly -> Hint(stringResource(R.string.calendar_weekly))
                Recurrence.Monthly -> Hint(stringResource(R.string.calendar_monthly))
                is Recurrence.Yearly -> {
                    val h = HebrewDate(HebrewDates.of(next.start).year, r.month, r.day)
                    val length = if (r.days > 1) " · " + pluralStringResource(R.plurals.calendar_days, r.days, r.days) else ""
                    Hint("${r.day} ${monthName(h)}$length · " + stringResource(R.string.calendar_begins, next.start.minusDays(1).format(dateFormat)))
                }
            }

            Text(stringResource(feast.about), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium)
            if (feast.passages.isNotEmpty()) {
                Text(stringResource(R.string.calendar_passages), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelMedium)
                PassageChips(feast.passages, books, onOpenVerse)
            }
            if (feast.newTestament.isNotEmpty()) {
                Text(stringResource(R.string.calendar_new_testament), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelMedium)
                PassageChips(feast.newTestament, books, onOpenVerse)
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Passages as chips in the reader's language ("లేవీయకాండం 23:5"); a tap opens the reader there. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PassageChips(passages: List<Passage>, books: List<Book>, onOpenVerse: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (p in passages) {
            val name = books.getOrNull(p.book - 1)?.name ?: continue
            val label = "$name ${p.chapter}:${p.verse}" + (p.toVerse?.let { "–$it" } ?: "")
            AssistChip(onClick = { onOpenVerse(p.verseId) }, label = { Text(label) })
        }
    }
}
