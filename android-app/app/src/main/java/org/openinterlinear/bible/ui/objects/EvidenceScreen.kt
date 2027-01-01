package org.openinterlinear.bible.ui.objects

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.BibleObject
import org.openinterlinear.bible.data.Evidence
import org.openinterlinear.bible.data.Find
import org.openinterlinear.bible.data.Ref
import org.openinterlinear.bible.data.VerseTextInfo
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.Topic
import org.openinterlinear.bible.ui.guide.BANNER
import org.openinterlinear.bible.ui.guide.RefChips
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.CodexPageTopBar
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.InkCard
import org.openinterlinear.bible.ui.theme.LinkText
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.PageTitle
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.SceneCard
import org.openinterlinear.bible.ui.theme.SectionTitle
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.page
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.verse
import org.openinterlinear.bible.ui.uiLanguage

/** The parts of the list, in order, by their key in evidence.json. */
private enum class Times(val key: String, @StringRes val label: Int) {
    KINGS("kings", R.string.evidence_kings),
    JESUS("jesus", R.string.evidence_jesus),
}

/** Events of the Bible that other writings and digs tell of too. */
@Composable
fun EvidenceListScreen(container: AppContainer, onBack: () -> Unit, onEvidence: (String) -> Unit) {
    val lang = uiLanguage()
    val all by produceState<List<Evidence>?>(null, lang) { value = container.objects.evidence(lang) }
    val bar = rememberBarScroll()
    PageScaffold(Modifier.barScroll(bar), topBar = { BackTopBar(stringResource(R.string.evidence_title), onBack, bar) }) { padding ->
        val list = all ?: return@PageScaffold Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        LazyColumn(
            contentPadding = padding.page(),
            verticalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            item {
                SceneCard(Topic.EVIDENCE.scene, picture = BANNER) {
                    Text(stringResource(R.string.evidence_intro), style = MaterialTheme.typography.bodyMedium)
                }
            }
            for (t in Times.entries) {
                item(key = t.key) { SectionTitle(stringResource(t.label), Modifier.padding(top = Codex.space.m)) }
                items(list.filter { it.group == t.key }, key = { it.key }) { e ->
                    InkCard(onClick = { onEvidence(e.key) }) {
                        val type = MaterialTheme.typography
                        Text(e.title, Modifier.semantics { heading() }, style = type.titleMedium)
                        Text(e.date, Modifier.padding(top = 1.dp), style = type.labelMedium, color = Codex.colors.rubric)
                        Text(e.source, Modifier.padding(top = 2.dp), style = type.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (list.any { it.inEnglish }) item {
                Text(stringResource(R.string.atlas_in_english), Modifier.padding(top = Codex.space.s), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
            }
        }
    }
}

/** One event: the Bible's words, what stands outside the Bible, how the two agree and what is unsure. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EvidenceScreen(container: AppContainer, key: String, onBack: () -> Unit, onOpenVerse: (Int) -> Unit, onFind: (String) -> Unit, onObject: (String) -> Unit) {
    val lang = uiLanguage()
    val store = container.objects
    val settings by container.settings.state.collectAsStateWithLifecycle()
    val item by produceState<Evidence?>(null, lang, key) { value = store.evidence(lang).firstOrNull { it.key == key } }
    val find by produceState<Find?>(null, item) { value = item?.find?.takeIf { it.isNotEmpty() }?.let { f -> store.finds(lang).firstOrNull { it.key == f } } }
    val model by produceState<BibleObject?>(null, item) { value = item?.model?.takeIf { it.isNotEmpty() }?.let { m -> store.objects(lang).firstOrNull { it.key == m } } }
    // In the Bible that the reader reads, or in one that has the passage.
    val text by produceState<VerseTextInfo?>(null, item, settings.verseText) {
        val key = item?.let { container.repository.textFor(settings.verseText, Ref.book(it.refs.first().verseId), lang) }
        value = container.repository.verseTextOptions().firstOrNull { it.key == key }
    }
    val passage by produceState("", item, text) { value = item?.let { i -> text?.let { container.repository.passage(i.refs.first(), it.key) } }.orEmpty() }
    val bar = rememberBarScroll()
    val scroll = rememberScrollState()
    PageScaffold(
        Modifier.barScroll(bar),
        topBar = { CodexPageTopBar(stringResource(R.string.evidence_title), item?.title.orEmpty(), titleShown = scroll.value > 160, onBack = onBack, scroll = bar) },
    ) { padding ->
        val e = item ?: return@PageScaffold Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        val type = MaterialTheme.typography
        val quiet = MaterialTheme.colorScheme.onSurfaceVariant
        val uri = LocalUriHandler.current
        Column(Modifier.verticalScroll(scroll).padding(padding).padding(horizontal = Codex.space.l).padding(bottom = Codex.space.xl)) {
            PageTitle(e.title)
            Text(e.date, Modifier.padding(top = Codex.space.xs), style = type.titleSmall, color = Codex.colors.rubric)
            if (passage.isNotEmpty()) InkCard(Modifier.padding(top = Codex.space.l), onClick = { onOpenVerse(e.refs.first().verseId) }) {
                Eyebrow(stringResource(R.string.evidence_bible))
                Text(passage, Modifier.padding(top = Codex.space.xs), style = type.bodyLarge.verse())
                Text(listOfNotNull(e.refs.first().label, text?.short).joinToString(" · "), Modifier.padding(top = Codex.space.xs), style = type.bodySmall, color = quiet)
            }
            InkCard(Modifier.padding(top = Codex.space.m)) {
                Eyebrow(stringResource(R.string.evidence_outside))
                if (e.quote.isNotEmpty()) Text(e.quote, Modifier.padding(top = Codex.space.xs), style = type.bodyLarge)
                Text(e.source, Modifier.padding(top = Codex.space.xs), style = if (e.quote.isEmpty()) type.bodyLarge else type.bodySmall, color = if (e.quote.isEmpty()) MaterialTheme.colorScheme.onSurface else quiet)
                if (e.quote.isNotEmpty()) Text(stringResource(R.string.evidence_quote_note), Modifier.padding(top = 2.dp), style = type.bodySmall, color = quiet)
            }
            SectionTitle(stringResource(R.string.evidence_match), Modifier.padding(top = Codex.space.l))
            Text(e.match, Modifier.padding(top = Codex.space.xs), style = type.bodyLarge)
            if (e.mind.isNotEmpty()) {
                SectionTitle(stringResource(R.string.evidence_mind), Modifier.padding(top = Codex.space.l))
                Text(e.mind, Modifier.padding(top = Codex.space.xs), style = type.bodyLarge)
            }
            RefChips(e.refs, onOpenVerse, Modifier.padding(top = Codex.space.s))
            FlowRow(Modifier.padding(top = Codex.space.s), horizontalArrangement = Arrangement.spacedBy(Codex.space.s), verticalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                find?.let { f -> Pill(f.name, { onFind(f.key) }, icon = painterResource(R.drawable.ic_picture)) }
                model?.let { m -> Pill(m.name, { onObject(m.key) }, icon = painterResource(R.drawable.ic_model)) }
            }
            LinkText(stringResource(R.string.evidence_page), { runCatching { uri.openUri(e.page) } }, Modifier.padding(top = Codex.space.s))
        }
    }
}
