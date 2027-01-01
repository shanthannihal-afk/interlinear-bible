package org.openinterlinear.bible.ui.guide

import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.ArticlePhoto
import org.openinterlinear.bible.data.GuideArticle
import org.openinterlinear.bible.data.IntroRef
import org.openinterlinear.bible.data.ObjectStore
import org.openinterlinear.bible.data.TimelineEra
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.ChoiceChips
import org.openinterlinear.bible.ui.Topic
import org.openinterlinear.bible.ui.TopicCards
import org.openinterlinear.bible.ui.articleLook
import org.openinterlinear.bible.ui.eraLook
import org.openinterlinear.bible.ui.objects.AssetPicture
import org.openinterlinear.bible.ui.objects.FailedDownload
import org.openinterlinear.bible.ui.objects.FetchPhotos
import org.openinterlinear.bible.ui.objects.PagePhoto
import org.openinterlinear.bible.ui.objects.WholePhoto
import org.openinterlinear.bible.ui.objects.photoRoom
import org.openinterlinear.bible.ui.theme.EmblemCard
import org.openinterlinear.bible.ui.theme.EmblemTile
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.SceneCard
import org.openinterlinear.bible.ui.theme.TintCard
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.LinkText
import org.openinterlinear.bible.ui.theme.bookAccent
import org.openinterlinear.bible.ui.theme.page
import org.openinterlinear.bible.ui.uiLanguage
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.CodexPageTopBar
import org.openinterlinear.bible.ui.theme.PageTitle
import org.openinterlinear.bible.ui.theme.headingGone
import androidx.compose.foundation.lazy.rememberLazyListState
import org.openinterlinear.bible.ui.theme.SectionTitle

/** "Life in Bible times": the timeline, then one card per article, about daily life or about customs and signs. Everything is stored in the app. */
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
    var signs by rememberSaveable { mutableStateOf(false) }
    val bar = rememberBarScroll()
    PageScaffold(Modifier.barScroll(bar), topBar = { BackTopBar(stringResource(R.string.guide_title), onBack, bar) }) { padding ->
        val list = articles ?: return@PageScaffold Loading(padding)
        val shown = list.filter { it.isSign == signs }
        LazyColumn(
            contentPadding = padding.page(),
            verticalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            item {
                SceneCard(Topic.LIFE.scene, picture = BANNER) {
                    Text(stringResource(R.string.guide_intro), style = MaterialTheme.typography.bodyMedium)
                }
            }
            item {
                TopicCards(
                    listOf(Topic.TIMELINE to onTimeline, Topic.CALENDAR to onCalendar, Topic.FAMILY to onFamily, Topic.MAPS to onAtlas),
                )
            }
            item {
                SectionTitle(stringResource(R.string.guide_articles), Modifier.padding(top = Codex.space.m))
                ChoiceChips(listOf(false to stringResource(R.string.guide_daily), true to stringResource(R.string.guide_signs)), signs) { signs = it }
                if (signs) Text(stringResource(R.string.guide_signs_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(shown, key = { it.key }) { a ->
                EmblemCard(articleLook(a.key), onClick = { onArticle(a.key) }) {
                    Text(a.title, style = MaterialTheme.typography.titleSmall)
                    Text(a.summary, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (shown.any { it.inEnglish || it.translation == "machine" }) {
                item { TranslationNote(inEnglish = shown.all { it.inEnglish }) }
            }
        }
    }
}

/** The height of the picture that opens a topic's own screen. */
internal val BANNER = 128.dp

/** An article's emblem and the first line of its title. */
private val ARTICLE_HEADING = 92.dp

/** One article: its sections, each with its photos and the verses it explains. */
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
    val store = container.objects
    val photos by produceState(emptyList<ArticlePhoto>(), lang, key) { value = store.articlePhotos(lang, key) }
    val states by store.states.collectAsStateWithLifecycle()
    val state = states[ObjectStore.plants(key)]
    var whole by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    FailedDownload(store, snackbar)
    val bar = rememberBarScroll()
    val listState = rememberLazyListState()
    PageScaffold(
        Modifier.barScroll(bar),
        topBar = {
            CodexPageTopBar(
                section = stringResource(if (family) R.string.family_title else R.string.guide_title),
                title = article?.title.orEmpty(),
                titleShown = listState.headingGone(ARTICLE_HEADING),
                onBack = onBack,
                scroll = bar,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val a = article ?: return@PageScaffold Loading(padding)
        LazyColumn(
            state = listState,
            contentPadding = padding.page(),
        ) {
            item {
                EmblemTile(articleLook(a.key), Modifier.padding(top = Codex.space.xs, bottom = Codex.space.s), size = 56.dp)
                PageTitle(a.title)
                Text(a.summary, Modifier.padding(top = Codex.space.s), style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (a.inEnglish || a.translation == "machine") TranslationNote(a.inEnglish)
                if (photos.isNotEmpty() && state != null && state != ObjectStore.State.Ready) {
                    FetchPhotos(store, ObjectStore.plants(key), photos.map { it.photo.file }, state, if (photos.size == 1) R.string.place_download else R.string.finds_download)
                }
            }
            itemsIndexed(a.sections) { i, s ->
                Column(Modifier.padding(top = Codex.space.l)) {
                    Text(s.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium,
                        color = Codex.colors.rubric)
                    Text(s.text, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyLarge)
                    RefChips(s.refs, onOpenVerse)
                    for (p in photos) if (p.section == i) ArticlePhotoView(store, p, state == ObjectStore.State.Ready) { whole = p.photo.key }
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
    photos.firstOrNull { it.photo.key == whole }?.let { p ->
        rememberPhoto(store, p, state == ObjectStore.State.Ready)?.let { WholePhoto(it, p.words) { whole = null } }
    }
}

/** The large photo of [of], once it is on the phone. */
@Composable
private fun rememberPhoto(store: ObjectStore, of: ArticlePhoto, ready: Boolean): Bitmap? {
    val photo by produceState<Bitmap?>(null, of, ready) {
        if (ready) value = withContext(Dispatchers.IO) { runCatching { BitmapFactory.decodeFile(store.photo(of.photo).path) }.getOrNull() }
    }
    return photo
}

/** A photo of an article, what it shows and who took it: small until the large one is on the phone. */
@Composable
private fun ArticlePhotoView(store: ObjectStore, of: ArticlePhoto, ready: Boolean, onOpen: () -> Unit) {
    val words: @Composable () -> Unit = {
        Text(if (of.photo.year.isEmpty()) of.words else "${of.words}, ${of.photo.year}", style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.finds_by, of.photo.author, of.photo.license), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (ready) Column(Modifier.padding(top = Codex.space.m), verticalArrangement = Arrangement.spacedBy(Codex.space.xs)) {
        val photo = rememberPhoto(store, of, true)
        // Its room is kept while it is being read, so that the page does not jump.
        if (photo != null) PagePhoto(photo, of.words, onOpen = onOpen)
        else Box(Modifier.photoRoom(of.ratio))
        words()
    } else Row(Modifier.padding(top = Codex.space.m), horizontalArrangement = Arrangement.spacedBy(Codex.space.m), verticalAlignment = Alignment.CenterVertically) {
        AssetPicture("plants/${of.photo.key}.webp", articleLook("figs"), 112.dp)
        Column(verticalArrangement = Arrangement.spacedBy(Codex.space.xs)) { words() }
    }
}

/** The whole Bible in twelve eras, each with the books whose story falls in it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimelineScreen(container: AppContainer, onBack: () -> Unit, onIntro: (Int) -> Unit, onAtlas: (String) -> Unit) {
    val lang = uiLanguage()
    val data by produceState<Pair<List<TimelineEra>, String>?>(null, lang) { value = container.repository.timeline(lang) }
    val bar = rememberBarScroll()
    PageScaffold(Modifier.barScroll(bar), topBar = { BackTopBar(stringResource(R.string.timeline_title), onBack, bar) }) { padding ->
        val (eras, note) = data ?: return@PageScaffold Loading(padding)
        val rail = MaterialTheme.colorScheme.outlineVariant
        LazyColumn(
            contentPadding = padding.page(),
        ) {
            item {
                SceneCard(Topic.TIMELINE.scene, Modifier.padding(bottom = Codex.space.m), picture = BANNER) {
                    Text(stringResource(R.string.timeline_intro), style = MaterialTheme.typography.bodyMedium)
                }
            }
            items(eras.size) { n ->
                val (era, books) = eras[n]
                val look = eraLook(era.key)
                // A continuous rail through the emblem of each era.
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    Box(
                        Modifier.width(44.dp).fillMaxHeight().drawBehind {
                            val cx = size.width / 2
                            val middle = 34.dp.toPx()
                            drawLine(rail, Offset(cx, if (n == 0) middle else 0f), Offset(cx, if (n == eras.lastIndex) middle else size.height),
                                strokeWidth = 3.dp.toPx())
                        },
                    ) { EmblemTile(look, Modifier.padding(top = 12.dp)) }
                    TintCard(look.color, Modifier.weight(1f).padding(start = Codex.space.s, bottom = Codex.space.m)) {
                        Text(era.dates, style = MaterialTheme.typography.labelMedium, color = Codex.colors.rubric)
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
