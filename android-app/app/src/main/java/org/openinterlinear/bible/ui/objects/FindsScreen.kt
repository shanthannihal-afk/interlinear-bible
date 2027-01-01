package org.openinterlinear.bible.ui.objects

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.BibleObject
import org.openinterlinear.bible.data.Evidence
import org.openinterlinear.bible.data.Find
import org.openinterlinear.bible.data.ModelFile
import org.openinterlinear.bible.data.ObjectStore
import org.openinterlinear.bible.data.ObjectStore.State
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.Topic
import org.openinterlinear.bible.ui.guide.BANNER
import org.openinterlinear.bible.ui.guide.RefChips
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.CodexPageTopBar
import org.openinterlinear.bible.ui.theme.Emblem
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.FloatingRound
import org.openinterlinear.bible.ui.theme.GoldProgress
import org.openinterlinear.bible.ui.theme.InkCard
import org.openinterlinear.bible.ui.theme.LinkText
import org.openinterlinear.bible.ui.theme.Look
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.PageTitle
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.SceneCard
import org.openinterlinear.bible.ui.theme.SectionTitle
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.page
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.safeEdges
import org.openinterlinear.bible.ui.theme.steerable
import org.openinterlinear.bible.ui.theme.zoomByWheel
import org.openinterlinear.bible.ui.uiLanguage

/** The parts of the list, in order, by their key in finds.json. */
private enum class Part(@StringRes val label: Int, val look: Look) {
    SCRIPTURE(R.string.finds_scripture, Look(Emblem.SCROLL, Color(0xFF6E5200))),
    KINGS(R.string.finds_kings, Look(Emblem.CROWN, Color(0xFF7A3B1E))),
    JESUS(R.string.finds_jesus, Look(Emblem.CROSS, Color(0xFFA3301F))),
}

private fun part(key: String) = Part.entries.first { it.name.equals(key, ignoreCase = true) }

/** What has really been found: scrolls, inscriptions and things of the Bible's world, in photos. */
@Composable
fun FindsScreen(container: AppContainer, onBack: () -> Unit, onFind: (String) -> Unit) {
    val lang = uiLanguage()
    val store = container.objects
    val finds by produceState<List<Find>?>(null, lang) { value = store.finds(lang) }
    val states by store.states.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    FailedDownload(store, snackbar)
    val bar = rememberBarScroll()
    PageScaffold(
        Modifier.barScroll(bar),
        topBar = { BackTopBar(stringResource(R.string.finds_title), onBack, bar) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val list = finds ?: return@PageScaffold Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        LazyColumn(
            contentPadding = padding.page(),
            verticalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            item {
                SceneCard(Topic.FINDS.scene, picture = BANNER) {
                    Text(stringResource(R.string.finds_intro), style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (states[ObjectStore.FINDS].let { it != null && it != State.Ready }) item { FetchPhotos(store, ObjectStore.FINDS, list.map { it.file }, states[ObjectStore.FINDS]) }
            for (p in Part.entries) {
                val here = list.filter { part(it.group) == p }
                if (here.isEmpty()) continue
                item(key = p.name) { SectionTitle(stringResource(p.label), Modifier.padding(top = Codex.space.m)) }
                items(here, key = { it.key }) { f ->
                    InkCard(onClick = { onFind(f.key) }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Codex.space.m), verticalAlignment = Alignment.CenterVertically) {
                            AssetPicture("finds/${f.key}.webp", p.look, 84.dp)
                            Column(Modifier.weight(1f)) {
                                Text(f.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                                Text(f.date, Modifier.padding(top = 1.dp), style = MaterialTheme.typography.labelMedium, color = Codex.colors.rubric)
                                Text(f.short, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            if (list.any { it.inEnglish }) item {
                Text(stringResource(R.string.atlas_in_english), Modifier.padding(top = Codex.space.s), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
            }
        }
    }
}

/** The way to get large photos, all of those that are downloaded as [key]; with [label], one of them. */
@Composable
internal fun FetchPhotos(store: ObjectStore, key: String, files: List<ModelFile>, state: State?, @StringRes label: Int = R.string.finds_download, note: Boolean = true) {
    Column(Modifier.padding(top = Codex.space.xs)) {
        if (state is State.Downloading) {
            GoldProgress(state.progress)
            Pill(stringResource(R.string.bibles_stop), { store.cancel(key) }, Modifier.padding(top = Codex.space.s))
        } else {
            Pill(
                stringResource(label, stringResource(R.string.objects_size_mb, (store.left(files) / 1_000_000f).coerceAtLeast(0.1f))),
                { store.download(key) }, icon = painterResource(R.drawable.ic_picture), emphasized = true,
            )
            if (note) Text(stringResource(R.string.finds_download_note), Modifier.padding(top = Codex.space.xs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Says so when a model or a photo could not be fetched. */
@Composable
internal fun FailedDownload(store: ObjectStore, snackbar: SnackbarHostState) {
    val failed by store.failed.collectAsStateWithLifecycle()
    val problem = stringResource(R.string.bibles_error_network)
    // The message lives in its own scope: clearing the failure starts the effect anew, which would take the message away.
    val scope = rememberCoroutineScope()
    LaunchedEffect(failed) {
        if (failed) {
            store.clearFailure()
            scope.launch { snackbar.showSnackbar(problem) }
        }
    }
}

/** One find: its photo, what it is, where it was found and is kept, and who took the photo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FindScreen(container: AppContainer, key: String, onBack: () -> Unit, onOpenVerse: (Int) -> Unit, onObject: (String) -> Unit, onEvidence: (String) -> Unit) {
    val lang = uiLanguage()
    val store = container.objects
    val all by produceState<List<Find>?>(null, lang) { value = store.finds(lang) }
    val models by produceState(emptyList<BibleObject>(), lang) { value = store.objects(lang) }
    val told by produceState(emptyList<Evidence>(), lang, key) { value = store.evidence(lang).filter { it.find == key } }
    val states by store.states.collectAsStateWithLifecycle()
    val state = states[ObjectStore.FINDS]
    val find = all?.firstOrNull { it.key == key }
    val photo by produceState<Bitmap?>(null, find, state == State.Ready) {
        if (find != null && state == State.Ready) value = withContext(Dispatchers.IO) { runCatching { BitmapFactory.decodeFile(store.photo(find).path) }.getOrNull() }
    }
    var whole by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    FailedDownload(store, snackbar)
    val bar = rememberBarScroll()
    val scroll = rememberScrollState()
    PageScaffold(
        Modifier.barScroll(bar),
        topBar = { CodexPageTopBar(stringResource(R.string.finds_title), find?.name.orEmpty(), titleShown = scroll.value > 900, onBack = onBack, scroll = bar) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val f = find ?: return@PageScaffold Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        val type = MaterialTheme.typography
        val uri = LocalUriHandler.current
        Column(Modifier.verticalScroll(scroll).padding(padding).padding(horizontal = Codex.space.l).padding(bottom = Codex.space.xl)) {
            val p = photo
            if (p != null) PagePhoto(p, f.name, Modifier.align(Alignment.CenterHorizontally)) { whole = true }
            else {
                AssetPicture("finds/${f.key}.webp", part(f.group).look, 160.dp, Modifier.align(Alignment.CenterHorizontally))
                if (state != null && state != State.Ready) FetchPhotos(store, ObjectStore.FINDS, all.orEmpty().map { it.file }, state)
            }
            PageTitle(f.name, Modifier.padding(top = Codex.space.l))
            Text(f.short, Modifier.padding(top = Codex.space.xs), style = type.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            for ((label, text) in listOf(R.string.finds_date to f.date, R.string.finds_found to f.found, R.string.finds_kept to f.kept)) {
                Eyebrow(stringResource(label), Modifier.padding(top = Codex.space.m))
                Text(text, style = type.bodyMedium)
            }
            Text(f.about, Modifier.padding(top = Codex.space.l), style = type.bodyLarge)
            RefChips(f.refs, onOpenVerse)
            LinkText(stringResource(R.string.finds_more), { runCatching { uri.openUri(f.more) } })
            if (told.isNotEmpty()) {
                Eyebrow(stringResource(R.string.evidence_title), Modifier.padding(top = Codex.space.l, bottom = Codex.space.xs))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Codex.space.s), verticalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                    for (e in told) Pill(e.title, { onEvidence(e.key) }, icon = painterResource(R.drawable.ic_both))
                }
            }
            val shown = models.filter { it.key in f.objects }
            if (shown.isNotEmpty()) {
                Eyebrow(stringResource(R.string.finds_models), Modifier.padding(top = Codex.space.l, bottom = Codex.space.xs))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Codex.space.s), verticalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                    for (o in shown) Pill(o.name, { onObject(o.key) }, icon = painterResource(R.drawable.ic_model))
                }
            }
            Eyebrow(stringResource(R.string.finds_credit), Modifier.padding(top = Codex.space.l))
            Text(stringResource(R.string.finds_by, f.author, f.license), style = type.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinkText(stringResource(R.string.finds_page), { runCatching { uri.openUri(f.page) } })
            if (f.licenseUrl.isNotEmpty()) LinkText(f.license, { runCatching { uri.openUri(f.licenseUrl) } })
        }
    }
    val p = photo
    if (whole && p != null) WholePhoto(p, find?.name.orEmpty()) { whole = false }
}

/** The photo on the whole screen, to be looked at closely. */
@Composable
internal fun WholePhoto(photo: Bitmap, name: String, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val scope = rememberCoroutineScope()
    val hand = remember(photo) { PhotoCamera(photo.width, photo.height) }
    val describe = stringResource(R.string.finds_photo, name)
    Box(Modifier.fillMaxSize().background(Color.Black).onSizeChanged { hand.room(it) }.moveByHand(hand, scope).zoomByWheel(hand) { by, at -> hand.move(Offset.Zero, by, at) }.steerable(alone = true).semantics { contentDescription = describe }) {
        Image(
            photo.asImageBitmap(), null,
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = hand.zoom
                scaleY = hand.zoom
                translationX = hand.x
                translationY = hand.y
            },
            contentScale = ContentScale.Fit,
        )
        Box(Modifier.windowInsetsPadding(safeEdges()).padding(10.dp)) {
            FloatingRound(rememberVectorPainter(Icons.Default.Close), stringResource(R.string.family_close), onClick = onClose)
        }
    }
}

/** The room of a photo on a page: as large as the page allows, but never more than 60% of the screen's height. */
@Composable
internal fun Modifier.photoRoom(ratio: Float): Modifier {
    val tallest = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } * 0.6f
    return heightIn(max = minOf(420.dp, tallest)).aspectRatio(ratio).clip(Codex.leaf)
}

/** A photo on a page; a tap opens it over the whole screen */
@Composable
internal fun PagePhoto(photo: Bitmap, of: String, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    Image(
        photo.asImageBitmap(), stringResource(R.string.finds_photo, of),
        modifier.photoRoom(photo.width.toFloat() / photo.height).clickable(onClickLabel = stringResource(R.string.finds_enlarge), role = Role.Image, onClick = onOpen),
        contentScale = ContentScale.Fit,
    )
}
