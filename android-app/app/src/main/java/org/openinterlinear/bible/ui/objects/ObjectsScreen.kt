package org.openinterlinear.bible.ui.objects

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.BibleObject
import org.openinterlinear.bible.data.ObjectStore.State
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.Topic
import org.openinterlinear.bible.ui.guide.BANNER
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.Emblem
import org.openinterlinear.bible.ui.theme.EmblemTile
import org.openinterlinear.bible.ui.theme.GoldProgress
import org.openinterlinear.bible.ui.theme.InkCard
import org.openinterlinear.bible.ui.theme.Look
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.SceneCard
import org.openinterlinear.bible.ui.theme.SectionTitle
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.page
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.uiLanguage

/** The parts of the list, in order, by their key in objects.json. */
private enum class Group(@StringRes val label: Int, val look: Look) {
    TABERNACLE(R.string.objects_tabernacle, Look(Emblem.TENT, Color(0xFF7A3B1E))),
    TEMPLE(R.string.objects_temple, Look(Emblem.TEMPLE, Color(0xFF6E5200))),
    STORIES(R.string.objects_stories, Look(Emblem.ARK, Color(0xFF1F6A8C))),
    JESUS(R.string.objects_jesus, Look(Emblem.CROSS, Color(0xFFA3301F))),
    GEMS(R.string.objects_gems, Look(Emblem.STAR, Color(0xFF5A4A78))),
}

private fun group(key: String) = Group.entries.first { it.name.equals(key, ignoreCase = true) }

/** Every object that can be seen in 3D, by where in the Bible it belongs. */
@Composable
fun ObjectsScreen(container: AppContainer, onBack: () -> Unit, onObject: (String) -> Unit) {
    val lang = uiLanguage()
    val store = container.objects
    val objects by produceState<List<BibleObject>?>(null, lang) { value = store.objects(lang) }
    val states by store.states.collectAsStateWithLifecycle()
    val failed by store.failed.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val problem = stringResource(R.string.bibles_error_network)
    LaunchedEffect(failed) {
        if (failed) {
            store.clearFailure()
            snackbar.showSnackbar(problem)
        }
    }
    val bar = rememberBarScroll()
    PageScaffold(
        Modifier.barScroll(bar),
        topBar = { BackTopBar(stringResource(R.string.objects_title), onBack, bar) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val list = objects ?: return@PageScaffold Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        // The photos that several objects wear count once.
        val left = remember(states, list) { store.left(list.flatMap { it.files }.distinctBy { it.name }) }
        LazyColumn(
            contentPadding = padding.page(),
            verticalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            item {
                SceneCard(Topic.OBJECTS.scene, picture = BANNER) {
                    Text(stringResource(R.string.objects_intro), style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (left > 0 && states.values.none { it is State.Downloading }) item {
                val describe = stringResource(R.string.objects_download_all_desc)
                Pill(
                    stringResource(R.string.objects_download_all, stringResource(R.string.objects_size_mb, left / 1_000_000f)),
                    { store.downloadAll() }, Modifier.padding(top = Codex.space.xs).semantics { contentDescription = describe },
                    icon = painterResource(R.drawable.ic_model),
                )
            }
            for (g in Group.entries) {
                val here = list.filter { group(it.group) == g }
                if (here.isEmpty()) continue
                item(key = g.name) { SectionTitle(stringResource(g.label), Modifier.padding(top = Codex.space.m)) }
                items(here, key = { it.key }) { o ->
                    val state = states[o.key]
                    InkCard(onClick = { onObject(o.key) }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Codex.space.m), verticalAlignment = Alignment.CenterVertically) {
                            ObjectPicture(o, 84.dp)
                            Column(Modifier.weight(1f)) {
                                Text(o.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                                Text(o.short, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (state is State.Downloading) GoldProgress(state.progress, Modifier.padding(top = Codex.space.s))
                                else Text(
                                    if (state == State.Ready) stringResource(R.string.bibles_downloaded) else stringResource(R.string.objects_size_mb, store.left(o.files) / 1_000_000f),
                                    Modifier.padding(top = Codex.space.xs), style = MaterialTheme.typography.labelMedium, color = Codex.colors.rubric,
                                )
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

/** A small picture of the model itself. */
@Composable
internal fun ObjectPicture(item: BibleObject, size: Dp) = AssetPicture("three/${item.key}.webp", group(item.group).look, size)

/** The small picture [name], stored in the app; [otherwise] where there is none. */
@Composable
internal fun AssetPicture(name: String, otherwise: Look, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    val picture by produceState<Bitmap?>(null, name) {
        value = withContext(Dispatchers.IO) { runCatching { context.assets.open(name).use(BitmapFactory::decodeStream) }.getOrNull() }
    }
    val p = picture
    if (p == null) Box(modifier.size(size), contentAlignment = Alignment.Center) { EmblemTile(otherwise, size = size * 0.7f) }
    else Image(p.asImageBitmap(), contentDescription = null, modifier.size(size).clip(Codex.leaf).background(MaterialTheme.colorScheme.surfaceContainerHigh))
}
