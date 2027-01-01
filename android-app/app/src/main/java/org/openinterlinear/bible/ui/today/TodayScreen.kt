package org.openinterlinear.bible.ui.today

import org.openinterlinear.bible.ui.rememberToday
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import java.time.DayOfWeek
import java.time.format.TextStyle
import org.openinterlinear.bible.calendar.feastsOn
import org.openinterlinear.bible.ui.calendar.MONTH_LIFE
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.calendar.FEASTS
import org.openinterlinear.bible.calendar.HebrewDates
import org.openinterlinear.bible.calendar.Recurrence
import org.openinterlinear.bible.calendar.nextOccurrence
import org.openinterlinear.bible.data.Book
import org.openinterlinear.bible.data.BookSection
import org.openinterlinear.bible.data.Mark
import org.openinterlinear.bible.data.Position
import org.openinterlinear.bible.data.ReadingPlan
import org.openinterlinear.bible.data.Ref
import org.openinterlinear.bible.data.readingLabel
import org.openinterlinear.bible.data.today
import org.openinterlinear.bible.ui.calendar.monthName
import org.openinterlinear.bible.ui.reader.color
import org.openinterlinear.bible.ui.seasonScene
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.SceneCard
import org.openinterlinear.bible.ui.theme.onScene
import org.openinterlinear.bible.ui.theme.page
import org.openinterlinear.bible.ui.theme.tint
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.CodexTopBar
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.GoldProgress
import org.openinterlinear.bible.ui.theme.InkCard
import org.openinterlinear.bible.ui.theme.LeafCard
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.SectionHeader
import org.openinterlinear.bible.ui.theme.bookAccent
import org.openinterlinear.bible.ui.theme.languageAccent
import org.openinterlinear.bible.ui.Topic
import org.openinterlinear.bible.ui.TopicCards
import org.openinterlinear.bible.ui.bibles.LanguageCard
import org.openinterlinear.bible.ui.bibles.languageToDownload
import org.openinterlinear.bible.ui.theme.SectionTitle
import org.openinterlinear.bible.ui.theme.verse
import org.openinterlinear.bible.ui.uiLanguage
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.barScroll

/**
 * The start screen: where you left off, the commandments, the world of the Bible, today in the Hebrew calendar,
 * then today's reading and what you have saved. Each card leads to the screen that holds the rest.
 */
@Composable
fun TodayScreen(
    container: AppContainer,
    onOpenChapter: (book: Int, chapter: Int) -> Unit,
    onOpenVerse: (verseId: Int) -> Unit,
    onPlans: () -> Unit,
    onCalendar: () -> Unit,
    onLaw: () -> Unit,
    onTimeline: () -> Unit,
    onMaps: () -> Unit,
    onGuide: () -> Unit,
    onFamily: () -> Unit,
    onObjects: () -> Unit,
    onFinds: () -> Unit,
    onEvidence: () -> Unit,
    onSaved: () -> Unit,
    /** Opens the chapter being read, at the verse where the reader stopped. */
    onContinue: () -> Unit,
) {
    val lang = uiLanguage()
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val settings by container.settings.state.collectAsStateWithLifecycle()
    val changes by container.downloads.changes.collectAsStateWithLifecycle()
    val books by produceState(emptyList<Book>(), lang, changes) { value = container.repository.books(lang) }
    val last by container.settings.lastPosition.collectAsStateWithLifecycle()
    val lastVerse by container.settings.lastVerse.collectAsStateWithLifecycle()
    val plan by container.user.plan.collectAsStateWithLifecycle()
    val marks by container.user.marks.collectAsStateWithLifecycle()
    val tipsDismissed by container.settings.tipsDismissed.collectAsStateWithLifecycle()
    val today = rememberToday()

    val bar = rememberBarScroll()
    PageScaffold(
        Modifier.barScroll(bar),
        topBar = {
            CodexTopBar(
                stringResource(R.string.app_name),
                eyebrow = today.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)),
                scroll = bar,
            )
        },
    ) { padding ->
        if (books.isEmpty()) return@PageScaffold
        val wanted = languageToDownload(container)
        LazyColumn(
            contentPadding = padding.page(top = Codex.space.s),
            verticalArrangement = Arrangement.spacedBy(Codex.space.m),
        ) {
            // Without its language everything below is in English.
            if (wanted != null) item(key = "language") { LanguageCard(container, wanted) }
            // Where the reader stopped comes first.
            item(key = "continue") {
                val pos = last ?: Position(1, 1)
                ContinueCard(container, pos, lastVerse, books, settings.verseText, started = last != null, onOpen = onContinue)
            }
            // What God told Israel to do and not to do, before everything else of the Bible's world.
            item(key = "law") { TopicCards(listOf(Topic.LAW to onLaw)) }
            // Then the world of the Bible: everything here is stored in the app.
            item(key = "explore") {
                SectionTitle(stringResource(R.string.explore_title), Modifier.padding(top = Codex.space.s, bottom = Codex.space.s))
                TopicCards(
                    listOf(
                        Topic.TIMELINE to onTimeline, Topic.MAPS to onMaps,
                        Topic.LIFE to onGuide, Topic.FAMILY to onFamily,
                        Topic.OBJECTS to onObjects, Topic.FINDS to onFinds,
                        Topic.EVIDENCE to onEvidence,
                    ),
                )
            }
            // The Hebrew calendar: today's date and the whole week, Sunday to the Sabbath.
            item(key = "calendar") {
                SectionHeader(stringResource(R.string.calendar_title), action = stringResource(R.string.open), onAction = onCalendar)
                CalendarCard(today, locale, onCalendar)
            }
            if (!tipsDismissed) item(key = "tips") { Tips { container.settings.setTipsDismissed(true) } }
            item(key = "plan") {
                SectionHeader(stringResource(R.string.plans_title), action = stringResource(R.string.see_all), onAction = onPlans)
                PlanCard(container, today, books, onOpenChapter, onPlans)
            }
            item(key = "saved") {
                SectionHeader(stringResource(R.string.saved_title), action = stringResource(R.string.see_all), onAction = onSaved)
                SavedCard(container, marks.values.toList(), lang, settings.verseText, onSaved, onOpenVerse)
            }
        }
    }
}

@Composable
private fun Tips(onDone: () -> Unit) {
    InkCard {
        Eyebrow(stringResource(R.string.tips_title))
        for (tip in listOf(R.string.tip_word, R.string.tip_verse, R.string.tip_links, R.string.tip_languages)) {
            Row(Modifier.padding(top = Codex.space.s)) {
                Box(Modifier.padding(top = 9.dp, end = Codex.space.s).size(5.dp).clip(CircleShape).background(Codex.colors.rubric))
                Text(stringResource(tip), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Pill(stringResource(R.string.tips_done), onDone, Modifier.padding(top = Codex.space.m))
    }
}

@Composable
private fun ContinueCard(container: AppContainer, pos: Position, verse: Int, books: List<Book>, verseText: String, started: Boolean, onOpen: () -> Unit) {
    val name = books.getOrNull(pos.book - 1)?.name.orEmpty()
    val first = Ref.id(pos.book, pos.chapter, verse.coerceAtLeast(1))
    val lang = uiLanguage()
    val snippet by produceState<String?>(null, first, verseText, lang) {
        value = container.repository.verses(listOf(first), verseText, lang).firstOrNull()?.text
    }
    LeafCard(Modifier.fillMaxWidth(), onClick = onOpen, container = tint(bookAccent(pos.book)), accent = bookAccent(pos.book)) {
        // A first-time reader sees where Genesis sits; the button says "Start reading".
        Eyebrow(if (started) stringResource(R.string.continue_reading) else stringResource(BookSection.of(pos.book).label))
        Text(
            stringResource(R.string.book_chapter, name, pos.chapter) + if (verse > 1) ":$verse" else "",
            Modifier.padding(top = Codex.space.s),
            style = MaterialTheme.typography.headlineMedium,
        )
        snippet?.let {
            Text(
                it,
                Modifier.padding(top = Codex.space.xs),
                style = MaterialTheme.typography.bodyMedium.verse(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Pill(
            stringResource(if (started) R.string.continue_action else R.string.start_reading),
            onOpen,
            Modifier.padding(top = Codex.space.m),
            icon = painterResource(R.drawable.ic_book),
            emphasized = true,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanCard(container: AppContainer, today: LocalDate, books: List<Book>, onOpenChapter: (Int, Int) -> Unit, onPlans: () -> Unit) {
    val state by container.user.plan.collectAsStateWithLifecycle()
    val plan = ReadingPlan.byId(state.planId)
    val day = state.today(today)
    if (plan == null || day == null) {
        InkCard(onClick = onPlans) {
            Text(stringResource(R.string.plan_none_title), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.plan_none_body), Modifier.padding(top = Codex.space.xs), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Pill(stringResource(R.string.plan_choose), onPlans, Modifier.padding(top = Codex.space.m), icon = painterResource(R.drawable.ic_checklist))
        }
        return
    }
    val done = state.done.count { it <= plan.days }
    if (done >= plan.days || day > plan.days) {
        InkCard(onClick = onPlans) {
            Text(stringResource(plan.title), style = MaterialTheme.typography.titleLarge)
            GoldProgress(done / plan.days.toFloat(), Modifier.padding(vertical = Codex.space.s))
            Text(stringResource(if (done >= plan.days) R.string.plan_finished else R.string.plan_progress, done, plan.days),
                style = MaterialTheme.typography.bodyMedium)
        }
        return
    }
    val chapters = plan.schedule[day - 1]
    val isDone = day in state.done
    LeafCard(
        Modifier.fillMaxWidth(),
        onClick = { onOpenChapter(chapters.first().book, chapters.first().chapter) },
        container = tint(Codex.colors.gold),
        accent = Codex.colors.gold,
    ) {
        Eyebrow(stringResource(R.string.plan_today, day), color = MaterialTheme.colorScheme.secondary)
        Text(readingLabel(chapters, books), Modifier.padding(top = Codex.space.s), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(plan.title), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        GoldProgress(done / plan.days.toFloat(), Modifier.padding(top = Codex.space.m, bottom = Codex.space.xs))
        Text(stringResource(R.string.plan_progress, done, plan.days), style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(Modifier.padding(top = Codex.space.m), horizontalArrangement = Arrangement.spacedBy(Codex.space.s)) {
            Pill(stringResource(R.string.plan_read), { onOpenChapter(chapters.first().book, chapters.first().chapter) },
                icon = painterResource(R.drawable.ic_book), emphasized = !isDone)
            Pill(stringResource(if (isDone) R.string.plan_mark_unread else R.string.plan_mark_read), { container.user.setDayDone(day, !isDone) },
                icon = painterResource(R.drawable.ic_checklist))
        }
    }
}

@Composable
private fun CalendarCard(today: LocalDate, locale: Locale, onOpen: () -> Unit) {
    val hebrew = remember(today) { HebrewDates.of(today) }
    val next = remember(today) {
        FEASTS.filter { it.recurrence is Recurrence.Yearly }.map { it to it.nextOccurrence(today) }.minByOrNull { it.second.start }
    }
    // The Hebrew week runs from Sunday to the Sabbath (Saturday).
    val week = remember(today) {
        val sunday = today.minusDays((today.dayOfWeek.value % 7).toLong())
        (0L..6L).map { sunday.plusDays(it) }
    }
    val gold = languageAccent(true)
    val colors = MaterialTheme.colorScheme
    // The land as it looks this month, under tonight's moon; below it the week.
    SceneCard(
        seasonScene(hebrew.month),
        picture = 112.dp,
        moon = hebrew.day,
        onClick = onOpen,
        below = {
            Row(Modifier.fillMaxWidth()) {
                for (day in week) {
                    val h = HebrewDates.of(day)
                    val isToday = day == today
                    val sabbath = day.dayOfWeek == DayOfWeek.SATURDAY
                    val holy = feastsOn(day).isNotEmpty() || h.day == 1
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 1.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isToday) gold.copy(alpha = 0.16f) else Color.Transparent)
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sabbath) colors.primary else colors.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Text(
                            day.dayOfMonth.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                        )
                        Text(h.day.toString(), style = MaterialTheme.typography.labelMedium, color = gold)
                        Box(
                            Modifier.padding(top = 2.dp).size(5.dp).clip(CircleShape)
                                .background(if (holy) Codex.colors.rubric else Color.Transparent),
                        )
                    }
                }
            }
            // Feasts and new moons this week, by name.
            val names = week.flatMap { day ->
                val label = day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
                feastsOn(day).filter { it.recurrence is Recurrence.Yearly }.map { "${stringResource(it.name)} ($label)" } +
                    (if (HebrewDates.of(day).day == 1) listOf("${stringResource(R.string.feast_newmoon)} ($label)") else emptyList())
            }.distinct()
            if (names.isNotEmpty()) {
                Text(stringResource(R.string.calendar_this_week, names.joinToString(", ")), Modifier.padding(top = Codex.space.xs),
                    style = MaterialTheme.typography.bodyMedium)
            }
            Text(stringResource(R.string.calendar_week_legend), Modifier.padding(top = Codex.space.xs),
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            next?.let { (feast, range) ->
                val days = ChronoUnit.DAYS.between(today, range.start).toInt()
                val whenText = if (days <= 0) stringResource(R.string.calendar_today) else pluralStringResource(R.plurals.calendar_in_days, days, days)
                Text(
                    stringResource(R.string.calendar_next, "${stringResource(feast.name)} · $whenText"),
                    Modifier.padding(top = Codex.space.xs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondary,
                )
            }
        },
    ) {
        Text(HebrewDates.hebrewText(hebrew), style = MaterialTheme.typography.headlineSmall, color = onScene(gold))
        Text("${hebrew.day} ${monthName(hebrew)} ${hebrew.year}", style = MaterialTheme.typography.titleMedium)
        MONTH_LIFE[hebrew.month]?.let { life ->
            Text(stringResource(life.season), style = MaterialTheme.typography.labelLarge, color = onScene(Codex.colors.rubric))
        }
    }
}

@Composable
private fun SavedCard(
    container: AppContainer,
    marks: List<Mark>,
    lang: String,
    verseText: String,
    onSaved: () -> Unit,
    onOpenVerse: (Int) -> Unit,
) {
    if (marks.isEmpty()) {
        InkCard {
            Text(stringResource(R.string.saved_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val latest = marks.maxBy { it.updated }
    val reference by produceState("", latest.verseId, lang) { value = container.repository.reference(latest.verseId, lang) }
    val text by produceState<String?>(null, latest.verseId, verseText) {
        value = container.repository.verses(listOf(latest.verseId), verseText, lang).firstOrNull()?.text
    }
    InkCard(onClick = onSaved) {
        Row(horizontalArrangement = Arrangement.spacedBy(Codex.space.l)) {
            Count(marks.count { it.bookmarked }, stringResource(R.string.saved_bookmarks))
            Count(marks.count { it.highlight != null }, stringResource(R.string.saved_highlights))
            Count(marks.count { !it.note.isNullOrEmpty() }, stringResource(R.string.saved_notes))
        }
    }
    InkCard(Modifier.padding(top = Codex.space.s), onClick = { onOpenVerse(latest.verseId) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            latest.highlight?.let { Box(Modifier.padding(end = Codex.space.s).size(10.dp).clip(CircleShape).background(it.color())) }
            Text(reference, style = MaterialTheme.typography.titleSmall, color = Codex.colors.rubric)
        }
        text?.let { Text(it, style = MaterialTheme.typography.bodyMedium.verse(), maxLines = 2, overflow = TextOverflow.Ellipsis) }
        latest.note?.let {
            Text("— $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary, maxLines = 2,
                overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Count(n: Int, label: String) {
    Column {
        Text("$n", style = MaterialTheme.typography.headlineSmall)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

