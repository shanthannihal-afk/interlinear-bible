package org.openinterlinear.bible.ui.books

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Book
import org.openinterlinear.bible.data.BookSection
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.CodexTopBar
import org.openinterlinear.bible.ui.theme.InkCard
import org.openinterlinear.bible.ui.theme.SectionHeader
import org.openinterlinear.bible.ui.theme.SegmentedToggle
import org.openinterlinear.bible.ui.theme.bookAccent
import org.openinterlinear.bible.ui.uiLanguage
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.barScroll

/**
 * The Bible tab: one testament at a time, its books in their traditional groups (Law,
 * History, Wisdom…). A book opens its chapters in a sheet.
 */
@Composable
fun BooksScreen(
    container: AppContainer,
    onOpen: (book: Int, chapter: Int) -> Unit,
    onIntro: (book: Int) -> Unit,
    onGuide: () -> Unit,
    onTimeline: () -> Unit,
    onCalendar: () -> Unit,
    onAtlas: () -> Unit,
    onFamily: () -> Unit = {},
) {
    val lang = uiLanguage()
    val books by produceState(emptyList<Book>(), lang) { value = container.repository.books(lang) }
    val last by container.settings.lastPosition.collectAsStateWithLifecycle()
    var testament by rememberSaveable { mutableStateOf(if ((last?.book ?: 1) > 39) "NT" else "OT") }
    var sheetFor by rememberSaveable { mutableIntStateOf(0) }

    val bar = rememberBarScroll()
    Scaffold(
        Modifier.barScroll(bar),
        topBar = { CodexTopBar(stringResource(R.string.tab_bible), eyebrow = stringResource(R.string.app_name), scroll = bar) },
    ) { padding ->
        if (books.isEmpty()) return@Scaffold
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 150.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Codex.space.l,
                end = Codex.space.l,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + Codex.space.xl,
            ),
            horizontalArrangement = Arrangement.spacedBy(Codex.space.s),
            verticalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            item(key = "toggle", span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(bottom = Codex.space.s)) {
                    SegmentedToggle(
                        listOf("OT" to stringResource(R.string.testament_old), "NT" to stringResource(R.string.testament_new)),
                        testament,
                        { testament = it },
                        Modifier.fillMaxWidth(),
                    )
                    Text(
                        stringResource(if (testament == "OT") R.string.testament_old_caption else R.string.testament_new_caption),
                        Modifier.padding(top = Codex.space.s, start = Codex.space.xs),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // Background to every book, stored in the app: the timeline, the calendar, life in
            // Bible times, Adam and Eve's family and the maps.
            item(key = "background", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                        InkCard(Modifier.weight(1f).fillMaxHeight(), onClick = onTimeline) {
                            Text(stringResource(R.string.timeline_title), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.timeline_short), Modifier.padding(top = 2.dp),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        InkCard(Modifier.weight(1f).fillMaxHeight(), onClick = onCalendar) {
                            Text(stringResource(R.string.calendar_title), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.calendar_short), Modifier.padding(top = 2.dp),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                        InkCard(Modifier.weight(1f).fillMaxHeight(), onClick = onGuide) {
                            Text(stringResource(R.string.guide_title), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.guide_short), Modifier.padding(top = 2.dp),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        InkCard(Modifier.weight(1f).fillMaxHeight(), onClick = onFamily) {
                            Text(stringResource(R.string.family_title), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.family_short), Modifier.padding(top = 2.dp),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    InkCard(onClick = onAtlas) {
                        Text(stringResource(R.string.atlas_title), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.atlas_short), Modifier.padding(top = 2.dp),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            for (section in BookSection.entries.filter { it.testament == testament }) {
                item(key = section.name, span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(stringResource(section.label), Modifier.padding(top = Codex.space.s))
                }
                items(books.filter { it.id in section.books }, key = { it.id }) { book ->
                    BookTile(book, reading = last?.book == book.id) { sheetFor = book.id }
                }
            }
        }
    }

    books.getOrNull(sheetFor - 1)?.let { book ->
        ChapterSheet(
            container = container,
            book = book,
            current = last?.takeIf { it.book == book.id }?.chapter ?: 0,
            onOpen = { chapter ->
                sheetFor = 0
                onOpen(book.id, chapter)
            },
            onIntro = {
                sheetFor = 0
                onIntro(book.id)
            },
            onDismiss = { sheetFor = 0 },
        )
    }
}

/** A book: its name, how many chapters, and a gold dot when it is the one being read. */
@Composable
private fun BookTile(book: Book, reading: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    val readingLabel = stringResource(R.string.reading_now)
    val chapters = pluralStringResource(R.plurals.chapter_count, book.chapters, book.chapters)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(colors.surfaceContainerLowest)
            .border(1.dp, if (reading) Codex.colors.gold else colors.outlineVariant, shape)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                if (reading) contentDescription = "${book.name}, $chapters, $readingLabel"
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.padding(start = Codex.space.s).width(4.dp).height(32.dp).background(bookAccent(book.id), CircleShape))
        Column(Modifier.weight(1f).padding(horizontal = Codex.space.m, vertical = Codex.space.s)) {
            Text(book.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(chapters, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
        if (reading) {
            Box(Modifier.padding(end = Codex.space.m).size(8.dp).clip(CircleShape).background(Codex.colors.gold))
        }
    }
}
