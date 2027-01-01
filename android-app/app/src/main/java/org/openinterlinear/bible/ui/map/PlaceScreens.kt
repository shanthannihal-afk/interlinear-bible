package org.openinterlinear.bible.ui.map

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Atlas
import org.openinterlinear.bible.data.MapLand
import org.openinterlinear.bible.data.ObjectStore
import org.openinterlinear.bible.data.ObjectStore.State
import org.openinterlinear.bible.data.PlacePhoto
import org.openinterlinear.bible.data.Record
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.Topic
import org.openinterlinear.bible.ui.guide.BANNER
import org.openinterlinear.bible.ui.guide.RefChips
import org.openinterlinear.bible.ui.objects.AssetPicture
import org.openinterlinear.bible.ui.objects.FetchPhotos
import org.openinterlinear.bible.ui.objects.PagePhoto
import org.openinterlinear.bible.ui.objects.WholePhoto
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.CodexPageTopBar
import org.openinterlinear.bible.ui.theme.Emblem
import org.openinterlinear.bible.ui.theme.Eyebrow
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
import org.openinterlinear.bible.ui.uiLanguage

/** A place where there is no picture of it. */
internal val PLACE_LOOK = Look(Emblem.STONE, Color(0xFF7A4A1E))

/** The places that people of the Bible named, era by era, with their stories and photos; and photos of the other places. */
@Composable
fun LandmarksScreen(container: AppContainer, onBack: () -> Unit, onPlace: (String) -> Unit) {
    val lang = uiLanguage()
    val store = container.objects
    val atlas by produceState<Atlas?>(null, lang) { value = container.repository.atlas(lang) }
    val photos by produceState<Map<String, PlacePhoto>?>(null) { value = store.places() }
    val states by store.states.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    FailedDownload(store, snackbar)
    val bar = rememberBarScroll()
    PageScaffold(Modifier.barScroll(bar), topBar = { BackTopBar(stringResource(R.string.landmarks_title), onBack, bar) }, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        val a = atlas
        val seen = photos
        if (a == null || seen == null) return@PageScaffold Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        // Each once, at the time of its story.
        val told = remember(a) { HashSet<String>().let { once -> a.maps.associateWith { m -> m.landmarks.map { it.place }.filter { once.add(it.key) } } } }
        val more = remember(a, seen) { a.places.values.filter { it.story == null && it.key in seen }.sortedBy { it.name }.chunked(3) }
        LazyColumn(
            contentPadding = padding.page(),
            verticalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            item {
                SceneCard(Topic.MAPS.scene, picture = BANNER) {
                    Text(stringResource(R.string.landmarks_intro), style = MaterialTheme.typography.bodyMedium)
                }
            }
            val state = states[ObjectStore.PLACES]
            if (state != null && state != State.Ready) item { FetchPhotos(store, ObjectStore.PLACES, seen.values.map { it.file }, state) }
            for (m in a.maps) {
                val here = told[m].orEmpty().ifEmpty { continue }
                item(key = m.era.key) { SectionTitle(m.era.name, Modifier.padding(top = Codex.space.m)) }
                items(here, key = { it.key }) { p ->
                    InkCard(onClick = { onPlace(p.key) }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Codex.space.m), verticalAlignment = Alignment.CenterVertically) {
                            AssetPicture("places/${p.key}.webp", PLACE_LOOK, 84.dp)
                            Column(Modifier.weight(1f)) {
                                Text(p.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                                p.meaning?.let { Text(it, Modifier.padding(top = 1.dp), style = MaterialTheme.typography.labelMedium, color = Codex.colors.rubric) }
                                Text(
                                    p.story.orEmpty(), Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            if (more.isNotEmpty()) item(key = "more") { SectionTitle(stringResource(R.string.landmarks_more), Modifier.padding(top = Codex.space.m)) }
            items(more, key = { it.first().key }) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(Codex.space.m)) {
                    for (p in row) Column(Modifier.weight(1f).clip(Codex.leaf).clickable(role = Role.Button) { onPlace(p.key) }.padding(vertical = Codex.space.xs), horizontalAlignment = Alignment.CenterHorizontally) {
                        AssetPicture("places/${p.key}.webp", PLACE_LOOK, 96.dp)
                        Text(p.name, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (a.inEnglish || a.translation == "machine") item {
                Text(
                    stringResource(if (a.inEnglish) R.string.atlas_in_english else R.string.machine_translated), Modifier.padding(top = Codex.space.s),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

/** One place: how it looks today, who named it and why, its verses, what else is recorded of it, and who took the photo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaceScreen(container: AppContainer, key: String, onBack: () -> Unit, onOpenVerse: (Int) -> Unit, onMap: (era: String, place: String) -> Unit, onRecord: (String) -> Unit) {
    val lang = uiLanguage()
    val store = container.objects
    val atlas by produceState<Atlas?>(null, lang) { value = container.repository.atlas(lang) }
    val photos by produceState<Map<String, PlacePhoto>?>(null) { value = store.places() }
    val land by produceState<MapLand?>(null, lang) { value = container.land.land(lang) }
    val recorded by produceState(emptyList<Record>(), lang, key) { value = store.records(lang).at(key) }
    val states by store.states.collectAsStateWithLifecycle()
    val view = photos?.get(key)
    val state = states[ObjectStore.place(key)]
    val photo by produceState<Bitmap?>(null, view, state == State.Ready) {
        if (view != null && state == State.Ready) value = withContext(Dispatchers.IO) { runCatching { BitmapFactory.decodeFile(store.photo(view).path) }.getOrNull() }
    }
    var whole by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    FailedDownload(store, snackbar)
    val bar = rememberBarScroll()
    val scroll = rememberScrollState()
    val place = atlas?.places?.get(key)
    PageScaffold(
        Modifier.barScroll(bar),
        topBar = { CodexPageTopBar(stringResource(R.string.landmarks_title), place?.name.orEmpty(), titleShown = scroll.value > 900, onBack = onBack, scroll = bar) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val a = atlas
        if (a == null || place == null || photos == null) return@PageScaffold Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        val type = MaterialTheme.typography
        val quiet = MaterialTheme.colorScheme.onSurfaceVariant
        val uri = LocalUriHandler.current
        Column(Modifier.verticalScroll(scroll).padding(padding).padding(horizontal = Codex.space.l).padding(bottom = Codex.space.xl)) {
            val p = photo
            if (p != null) PagePhoto(p, place.name, Modifier.align(Alignment.CenterHorizontally)) { whole = true }
            else if (view != null) {
                AssetPicture("places/$key.webp", PLACE_LOOK, 160.dp, Modifier.align(Alignment.CenterHorizontally))
                if (state != null && state != State.Ready) {
                    FetchPhotos(store, ObjectStore.place(key), listOf(view.file), state, R.string.place_download, note = false)
                    val all = states[ObjectStore.PLACES]
                    if (all != null && all != State.Ready && state !is State.Downloading) FetchPhotos(store, ObjectStore.PLACES, photos.orEmpty().values.map { it.file }, all, R.string.place_download_all)
                }
            }
            PageTitle(place.name, Modifier.padding(top = if (view == null) 0.dp else Codex.space.l))
            place.meaning?.let {
                Eyebrow(stringResource(R.string.place_name), Modifier.padding(top = Codex.space.m))
                Text(it, style = type.titleMedium)
            }
            place.story?.let { Text(it, Modifier.padding(top = Codex.space.m), style = type.bodyLarge) }
            place.note?.let { Text(it, Modifier.padding(top = Codex.space.m), style = type.bodyLarge) }
            Eyebrow(stringResource(R.string.place_today), Modifier.padding(top = Codex.space.m))
            Text(place.todayIn(lang), style = type.bodyMedium)
            heightOf(land?.heights?.get(key), lang)?.let { Text(it, style = type.bodyMedium, color = quiet) }
            RefChips(place.refs, onOpenVerse)
            if (recorded.isNotEmpty()) {
                Eyebrow(stringResource(R.string.records_here), Modifier.padding(top = Codex.space.l, bottom = Codex.space.xs))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Codex.space.s), verticalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                    // The miracles of a place are told on one page, which has no name but the place's.
                    for (r in recorded) Pill(if (r.items.isEmpty()) r.name else stringResource(R.string.records_miracles_title), { onRecord(r.key) })
                }
            }
            Pill(stringResource(R.string.place_on_map), { onMap(a.mapOf(place).era.key, key) }, Modifier.padding(top = Codex.space.l), icon = painterResource(R.drawable.ic_globe), emphasized = true)
            if (view != null) {
                Eyebrow(stringResource(R.string.finds_credit), Modifier.padding(top = Codex.space.l))
                Text(stringResource(R.string.place_our_time), style = type.bodySmall, color = quiet)
                if (view.year.isNotEmpty()) Text(stringResource(R.string.place_taken, view.year), style = type.bodySmall, color = quiet)
                Text(stringResource(R.string.finds_by, view.author, view.license), style = type.bodySmall, color = quiet)
                LinkText(stringResource(R.string.finds_page), { runCatching { uri.openUri(view.page) } })
                if (view.licenseUrl.isNotEmpty()) LinkText(view.license, { runCatching { uri.openUri(view.licenseUrl) } })
            }
        }
    }
    val p = photo
    if (whole && p != null) WholePhoto(p, place?.name.orEmpty()) { whole = false }
}

/** What the place [key] looks like today: its large photo with the maker once that is on the phone, else the small one in the app. */
@Composable
internal fun PlaceView(store: ObjectStore, key: String, name: String, modifier: Modifier = Modifier) {
    val view by produceState<PlacePhoto?>(null, key) { value = store.places()[key] }
    val states by store.states.collectAsStateWithLifecycle()
    val ready = states[ObjectStore.place(key)] == State.Ready
    val photo by produceState<Bitmap?>(null, view, ready) {
        val v = view
        if (v != null && ready) value = withContext(Dispatchers.IO) { runCatching { BitmapFactory.decodeFile(store.photo(v).path) }.getOrNull() }
    }
    var whole by rememberSaveable { mutableStateOf(false) }
    val p = photo
    if (p == null) AssetPicture("places/$key.webp", PLACE_LOOK, 160.dp, modifier)
    else {
        PagePhoto(p, name, modifier) { whole = true }
        view?.let { Text(stringResource(R.string.finds_by, it.author, it.license), modifier.padding(top = Codex.space.xs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (whole) WholePhoto(p, name) { whole = false }
    }
}

/** Says so when a photo could not be fetched. */
@Composable
private fun FailedDownload(store: ObjectStore, snackbar: SnackbarHostState) {
    val failed by store.failed.collectAsStateWithLifecycle()
    val problem = stringResource(R.string.bibles_error_network)
    LaunchedEffect(failed) {
        if (failed) {
            store.clearFailure()
            snackbar.showSnackbar(problem)
        }
    }
}
