package org.openinterlinear.bible.ui.intro

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Book
import org.openinterlinear.bible.data.BookIntro
import org.openinterlinear.bible.data.IntroFind
import org.openinterlinear.bible.data.MapWorld
import org.openinterlinear.bible.data.PlaceRole
import org.openinterlinear.bible.data.BookSection
import org.openinterlinear.bible.data.LifeTopic
import org.openinterlinear.bible.ui.guide.RefChips
import org.openinterlinear.bible.ui.theme.InkCard
import org.openinterlinear.bible.ui.theme.LinkText
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.bookAccent
import org.openinterlinear.bible.ui.theme.family
import org.openinterlinear.bible.ui.uiLanguage
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.CodexPageTopBar
import org.openinterlinear.bible.ui.theme.PageTitle
import org.openinterlinear.bible.ui.theme.headingGone
import org.openinterlinear.bible.ui.theme.SectionTitle

/** A book's story: what it is about, why and when it was written, and what archaeology has found. */
@Composable
fun BookIntroScreen(
    container: AppContainer,
    bookId: Int,
    onBack: () -> Unit,
    onOpenVerse: (Int) -> Unit,
    onOpenChapter: (book: Int, chapter: Int) -> Unit,
    onGuide: (String?) -> Unit,
    onTimeline: () -> Unit,
    onAtlas: (era: String?, place: String?) -> Unit,
) {
    val lang = uiLanguage()
    val settings by container.settings.state.collectAsStateWithLifecycle()
    val book by produceState<Book?>(null, lang) { value = container.repository.books(lang).getOrNull(bookId - 1) }
    val intro by produceState<BookIntro?>(null, lang) { value = container.repository.intro(bookId, lang) }
    val world by produceState<MapWorld?>(null) { value = container.repository.mapWorld() }
    val guideTitles by produceState(emptyMap<String, String>(), lang) {
        value = container.repository.guide(lang).associate { it.key to it.title }
    }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val bar = rememberBarScroll()
    PageScaffold(
        Modifier.barScroll(bar),
        topBar = {
            // Named like the link that leads here, so the page is not mistaken for the chapter.
            CodexPageTopBar(
                section = stringResource(R.string.intro_about_book),
                title = book?.name.orEmpty(),
                titleShown = listState.headingGone(64.dp),
                onBack = onBack,
                scroll = bar,
            )
        },
    ) { padding ->
        val i = intro
        if (i == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@PageScaffold
        }
        LazyColumn(state = listState, contentPadding = padding) {
            item {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    // As on the book's sheet: its group, its name, then its name in the original.
                    Eyebrow(stringResource(BookSection.of(bookId).label), color = bookAccent(bookId))
                    PageTitle(book?.name.orEmpty(), Modifier.padding(top = 8.dp), MaterialTheme.typography.headlineMedium)
                    Text(
                        i.original,
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = settings.originalFont.family,
                        color = bookAccent(bookId),
                    )
                    Text("${i.translit} · ${i.meaning}", style = MaterialTheme.typography.titleMedium, fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    // Facts, not buttons: shown as quiet tags.
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Tag(i.genre)
                        book?.let { Tag(stringResource(R.string.intro_chapters, it.chapters)) }
                    }
                    Pill(
                        stringResource(R.string.start_reading),
                        { onOpenChapter(bookId, 1) },
                        Modifier.padding(top = 12.dp),
                        icon = painterResource(R.drawable.ic_book),
                        emphasized = true,
                    )
                    if (i.inEnglish) {
                        Text(stringResource(R.string.intro_in_english), Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                    } else if (i.translation == "machine") {
                        Text(stringResource(R.string.machine_translated), Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
            item { Facts(i) }
            item { Section(stringResource(R.string.intro_summary)); Body(i.summary) }
            item { Themes(i.themes) }
            if (i.verses.isNotEmpty()) item { KeyVerses(i, book, onOpenVerse) }
            item { Section(stringResource(R.string.intro_purpose)); Body(i.purpose) }
            i.timeline?.let { t ->
                item {
                    Section(stringResource(R.string.intro_when))
                    BookTimelineView(t, bookAccent(bookId), onTimeline, Modifier.padding(horizontal = 16.dp))
                }
            }
            if (i.world.isNotBlank()) item { Section(stringResource(R.string.intro_world)); Body(i.world) }
            if (i.life.isNotEmpty()) item { DailyLife(i.life, guideTitles, onOpenVerse, onGuide) }
            item { Section(stringResource(R.string.intro_history)); Body(i.history) }
            item {
                Section(stringResource(R.string.intro_map))
                BibleMap(
                    world, i.markers, selected, onSelect = { selected = it },
                    modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(300.dp),
                )
                Legend(i)
                Text(stringResource(R.string.intro_map_hint), Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                // The same places on the map of the book's time, with today's borders.
                val era = i.timeline?.let { t -> t.eras.getOrNull(t.events.first)?.key }
                LinkText(stringResource(R.string.atlas_open), { onAtlas(era, selected) }, Modifier.padding(horizontal = 16.dp))
                val roleNames = PlaceRole.entries.associateWith { roleName(it) }
                selected?.let { key -> i.markers.firstOrNull { it.place.key == key } }?.let { m ->
                    Text(
                        m.place.name + " · " + m.roles.sorted().joinToString(", ") { roleNames.getValue(it) },
                        Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            if (i.finds.isNotEmpty()) {
                item { Section(stringResource(R.string.intro_finds)) }
                items(i.finds, key = { it.key }) { f ->
                    FindCard(f, selected = f.site.key == selected) {
                        selected = f.site.key
                        // Bring the map into view to show where it was found.
                        scope.launch { listState.animateScrollToItem(mapIndex(i)) }
                    }
                }
            }
            item {
                Text(stringResource(R.string.intro_note), Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Position of the map in the list: header, facts, summary, themes, verses?, purpose, timeline?, world?, life?, history, map. */
private fun mapIndex(i: BookIntro) = 6 +
    listOf(i.verses.isNotEmpty(), i.timeline != null, i.world.isNotBlank(), i.life.isNotEmpty()).count { it }

/** Customs of daily life that explain the book, each with its verses and a link to the guide. */
@Composable
private fun DailyLife(life: List<LifeTopic>, guideTitles: Map<String, String>, onOpenVerse: (Int) -> Unit, onGuide: (String?) -> Unit) {
    Section(stringResource(R.string.intro_life))
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (topic in life) {
            InkCard {
                Text(topic.title, style = MaterialTheme.typography.titleSmall)
                Text(topic.text, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium)
                RefChips(topic.refs, onOpenVerse)
                topic.guide?.let { g -> guideTitles[g] }?.let { title ->
                    LinkText(stringResource(R.string.intro_life_more, title), { onGuide(topic.guide) })
                }
            }
        }
        LinkText(stringResource(R.string.guide_title), { onGuide(null) })
    }
}

@Composable
private fun Facts(i: BookIntro) {
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = Codex.leaf,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Fact(stringResource(R.string.intro_author), i.author)
            Fact(stringResource(R.string.intro_date), i.date)
            Fact(stringResource(R.string.intro_written), i.written)
            Fact(stringResource(R.string.intro_audience), i.audience)
        }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    // The Bible does not say, so the app says nothing.
    if (value.isBlank()) return
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Codex.colors.rubric)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Section(title: String) {
    SectionTitle(title, Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp))
}

/** A label that is not a button: genre, chapter count, theme. */
@Composable
private fun Tag(text: String) {
    Text(
        text,
        Modifier
            .padding(vertical = 4.dp)
            .clip(Codex.pill)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun Body(text: String) {
    Text(text, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodyLarge)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Themes(themes: List<String>) {
    Section(stringResource(R.string.intro_themes))
    FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (t in themes) Tag(t)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeyVerses(i: BookIntro, book: Book?, onOpenVerse: (Int) -> Unit) {
    Section(stringResource(R.string.intro_key_verses))
    FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (v in i.verses) {
            AssistChip(onClick = { onOpenVerse(v.verseId) }, label = { Text("${book?.name.orEmpty()} ${v.label}") })
        }
    }
}

@Composable
private fun roleName(role: PlaceRole) = stringResource(
    when (role) {
        PlaceRole.WRITTEN -> R.string.intro_role_written
        PlaceRole.SETTING -> R.string.intro_role_setting
        PlaceRole.FIND -> R.string.intro_role_find
    },
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend(i: BookIntro) {
    val present = PlaceRole.entries.filter { r -> i.markers.any { r in it.roles } }
    FlowRow(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        for (r in present) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(roleColor(setOf(r))))
                Text(roleName(r), Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun FindCard(f: IntroFind, selected: Boolean, onClick: () -> Unit) {
    OutlinedCard(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clickable(onClick = onClick),
        colors = if (selected) CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        else CardDefaults.outlinedCardColors(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(f.name, style = MaterialTheme.typography.titleSmall)
            Text(f.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(f.note, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.tertiary))
                Text(stringResource(R.string.intro_found_at, f.site.name), Modifier.padding(start = 6.dp),
                    style = MaterialTheme.typography.labelMedium)
            }
            Text(stringResource(R.string.intro_kept, f.kept), Modifier.padding(start = 14.dp),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
