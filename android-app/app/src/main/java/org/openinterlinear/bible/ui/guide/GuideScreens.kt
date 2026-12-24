package org.openinterlinear.bible.ui.guide

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.GuideArticle
import org.openinterlinear.bible.data.IntroRef
import org.openinterlinear.bible.data.TimelineEra
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.InkCard
import org.openinterlinear.bible.ui.theme.LeafCard
import org.openinterlinear.bible.ui.theme.LinkText
import org.openinterlinear.bible.ui.theme.bookAccent
import org.openinterlinear.bible.ui.uiLanguage
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.CodexPageTopBar
import org.openinterlinear.bible.ui.theme.PageTitle
import org.openinterlinear.bible.ui.theme.headingGone
import androidx.compose.foundation.lazy.rememberLazyListState
import org.openinterlinear.bible.ui.theme.SectionTitle

/** "Life in Bible times": the timeline, then one card per article. Everything is stored in the app. */
@Composable
fun GuideScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onArticle: (String) -> Unit,
    onTimeline: () -> Unit,
    onCalendar: () -> Unit,
    onFamily: () -> Unit = {},
    onAtlas: () -> Unit = {},
) {
    val lang = uiLanguage()
    val articles by produceState<List<GuideArticle>?>(null, lang) { value = container.repository.guide(lang) }
    val bar = rememberBarScroll()
    Scaffold(Modifier.barScroll(bar), topBar = { BackTopBar(stringResource(R.string.guide_title), onBack, bar) }) { padding ->
        val list = articles ?: return@Scaffold Loading(padding)
        LazyColumn(
            contentPadding = PaddingValues(
                start = Codex.space.l, end = Codex.space.l,
                top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + Codex.space.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            item {
                Text(stringResource(R.string.guide_intro), Modifier.padding(bottom = Codex.space.s),
                    style = MaterialTheme.typography.bodyLarge)
            }
            item {
                LeafCard(Modifier.fillMaxWidth(), onClick = onTimeline, accent = Codex.colors.gold) {
                    Text(stringResource(R.string.timeline_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.timeline_caption), Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                LeafCard(Modifier.fillMaxWidth(), onClick = onAtlas, accent = Codex.colors.hebrew) {
                    Text(stringResource(R.string.atlas_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.atlas_caption), Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                LeafCard(Modifier.fillMaxWidth(), onClick = onCalendar, accent = Codex.colors.rubric) {
                    Text(stringResource(R.string.calendar_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.calendar_short), Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                LeafCard(Modifier.fillMaxWidth(), onClick = onFamily, accent = Codex.colors.greek) {
                    Text(stringResource(R.string.family_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.family_short), Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item { SectionTitle(stringResource(R.string.guide_articles), Modifier.padding(top = Codex.space.m)) }
            items(list, key = { it.key }) { a ->
                InkCard(onClick = { onArticle(a.key) }) {
                    Text(a.title, style = MaterialTheme.typography.titleSmall)
                    Text(a.summary, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (list.any { it.inEnglish || it.translation == "machine" }) {
                item { TranslationNote(inEnglish = list.all { it.inEnglish }) }
            }
        }
    }
}

/** One article: its sections, each with the verses it explains. */
@Composable
fun GuideArticleScreen(
    container: AppContainer,
    key: String,
    onBack: () -> Unit,
    onOpenVerse: (Int) -> Unit,
    onArticle: (String) -> Unit,
) {
    val lang = uiLanguage()
    val family = key.startsWith("family-")
    val articles by produceState<List<GuideArticle>?>(null, lang) { value = container.repository.guide(lang, family) }
    val index = articles?.indexOfFirst { it.key == key } ?: -1
    val article = articles?.getOrNull(index)
    val bar = rememberBarScroll()
    val listState = rememberLazyListState()
    Scaffold(
        Modifier.barScroll(bar),
        topBar = {
            CodexPageTopBar(
                section = stringResource(if (family) R.string.family_title else R.string.guide_title),
                title = article?.title.orEmpty(),
                titleShown = listState.headingGone(),
                onBack = onBack,
                scroll = bar,
            )
        },
    ) { padding ->
        val a = article ?: return@Scaffold Loading(padding)
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = Codex.space.l, end = Codex.space.l,
                top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + Codex.space.xl,
            ),
        ) {
            item {
                PageTitle(a.title, Modifier.padding(top = Codex.space.xs))
                Text(a.summary, Modifier.padding(top = Codex.space.s), style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (a.inEnglish || a.translation == "machine") TranslationNote(a.inEnglish)
            }
            items(a.sections) { s ->
                Column(Modifier.padding(top = Codex.space.l)) {
                    Text(s.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium,
                        color = Codex.colors.rubric)
                    Text(s.text, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyLarge)
                    RefChips(s.refs, onOpenVerse)
                }
            }
            articles?.getOrNull(index + 1)?.let { next ->
                item {
                    LinkText(stringResource(R.string.guide_next, next.title), { onArticle(next.key) },
                        Modifier.padding(top = Codex.space.l))
                }
            }
        }
    }
}

/** The whole Bible in twelve eras, each with the books whose story falls in it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimelineScreen(container: AppContainer, onBack: () -> Unit, onIntro: (Int) -> Unit, onAtlas: (String) -> Unit) {
    val lang = uiLanguage()
    val data by produceState<Pair<List<TimelineEra>, String>?>(null, lang) { value = container.repository.timeline(lang) }
    val bar = rememberBarScroll()
    Scaffold(Modifier.barScroll(bar), topBar = { BackTopBar(stringResource(R.string.timeline_title), onBack, bar) }) { padding ->
        val (eras, note) = data ?: return@Scaffold Loading(padding)
        val rail = MaterialTheme.colorScheme.outlineVariant
        val gold = Codex.colors.gold
        LazyColumn(
            contentPadding = PaddingValues(
                start = Codex.space.l, end = Codex.space.l,
                top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + Codex.space.xl,
            ),
        ) {
            item {
                Text(stringResource(R.string.timeline_intro), Modifier.padding(bottom = Codex.space.m),
                    style = MaterialTheme.typography.bodyLarge)
            }
            items(eras.size) { n ->
                val (era, books) = eras[n]
                // A continuous rail with a gold dot for each era.
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    Box(
                        Modifier.width(20.dp).fillMaxHeight().drawBehind {
                            val cx = size.width / 2
                            val dotY = 22.dp.toPx()
                            drawLine(rail, Offset(cx, if (n == 0) dotY else 0f), Offset(cx, if (n == eras.lastIndex) dotY else size.height),
                                strokeWidth = 2.dp.toPx())
                            drawCircle(gold, radius = 6.dp.toPx(), center = Offset(cx, dotY))
                        },
                    )
                    Column(Modifier.weight(1f).padding(start = Codex.space.s, bottom = Codex.space.l)) {
                        Text(era.dates, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.labelMedium,
                            color = Codex.colors.rubric)
                        Text(era.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                        Text(era.summary, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium)
                        if (era.powers.isNotBlank()) {
                            Text(stringResource(R.string.timeline_powers, era.powers), Modifier.padding(top = 4.dp),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        LinkText(stringResource(R.string.atlas_show_era), { onAtlas(era.key) })
                        if (books.isNotEmpty()) {
                            FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (b in books) {
                                    AssistChip(
                                        onClick = { onIntro(b.id) },
                                        label = { Text(b.name, color = bookAccent(b.id)) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                Text(note, Modifier.padding(top = Codex.space.s), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Verse references as chips that open the verse. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RefChips(refs: List<IntroRef>, onOpenVerse: (Int) -> Unit, modifier: Modifier = Modifier) {
    if (refs.isEmpty()) return
    FlowRow(modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (r in refs) AssistChip(onClick = { onOpenVerse(r.verseId) }, label = { Text(r.label) })
    }
}

@Composable
private fun TranslationNote(inEnglish: Boolean) {
    Text(
        stringResource(if (inEnglish) R.string.intro_in_english else R.string.machine_translated),
        Modifier.padding(top = Codex.space.s),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.tertiary,
    )
}

@Composable
private fun Loading(padding: PaddingValues) {
    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}
