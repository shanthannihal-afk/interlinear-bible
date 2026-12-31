package org.openinterlinear.bible.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Atlas
import org.openinterlinear.bible.data.AtlasMap
import org.openinterlinear.bible.data.AtlasRoute
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.Topic
import org.openinterlinear.bible.ui.eraLook
import org.openinterlinear.bible.ui.guide.BANNER
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.EmblemCard
import org.openinterlinear.bible.ui.theme.EmblemTile
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.SceneCard
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.page
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.uiLanguage

/**
 * "Maps, then and now": every era with its journeys, to choose from. The map itself then has
 * the whole screen. [onMap] opens the map of an era, or one of its journeys.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapsScreen(container: AppContainer, onBack: () -> Unit, onMap: (era: String, route: String?) -> Unit, onLandmarks: () -> Unit, onRecords: (String) -> Unit) {
    val lang = uiLanguage()
    val atlas by produceState<Atlas?>(null, lang) { value = container.repository.atlas(lang) }
    val bar = rememberBarScroll()
    PageScaffold(Modifier.barScroll(bar), topBar = { BackTopBar(stringResource(R.string.atlas_title), onBack, bar) }) { padding ->
        val a = atlas ?: return@PageScaffold Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        LazyColumn(
            contentPadding = padding.page(),
            verticalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            item {
                SceneCard(Topic.MAPS.scene, picture = BANNER) {
                    Text(stringResource(R.string.atlas_caption), style = MaterialTheme.typography.bodyMedium)
                }
            }
            item(key = "landmarks") {
                EmblemCard(PLACE_LOOK, onClick = onLandmarks) {
                    Text(stringResource(R.string.landmarks_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.landmarks_short), Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(RecordKind.entries, key = { it.key }) { k ->
                EmblemCard(k.look, onClick = { onRecords(k.key) }) {
                    Text(stringResource(k.title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(k.short), Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(a.maps, key = { it.era.key }) { m ->
                EmblemCard(eraLook(m.era.key), onClick = { onMap(m.era.key, null) }) {
                    Text(m.moment, style = MaterialTheme.typography.labelMedium, color = Codex.colors.rubric)
                    Text(m.era.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                    Text(m.caption, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    for ((group, routes) in m.routes.groupBy { it.group }) {
                        group?.let { groupName(it) }?.let {
                            Text(stringResource(it), Modifier.padding(top = Codex.space.m), style = MaterialTheme.typography.labelMedium, color = Codex.colors.rubric)
                        }
                        FlowRow(
                            Modifier.padding(top = Codex.space.s),
                            horizontalArrangement = Arrangement.spacedBy(Codex.space.s),
                            verticalArrangement = Arrangement.spacedBy(Codex.space.s),
                        ) {
                            for (r in routes) JourneyPill(r) { onMap(m.era.key, r.key) }
                        }
                    }
                }
            }
            if (a.inEnglish || a.translation == "machine") item {
                Text(
                    stringResource(if (a.inEnglish) R.string.atlas_in_english else R.string.machine_translated),
                    Modifier.padding(top = Codex.space.s),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

/** What the journeys of one group are listed under. */
private fun groupName(group: String) = when (group) {
    "apostles" -> R.string.atlas_group_apostles
    "paul" -> R.string.atlas_group_paul
    "letters" -> R.string.atlas_group_letters
    else -> null
}

/** The way into a journey: its name, with a play mark in its colour on the map. */
@Composable
internal fun JourneyPill(route: AtlasRoute, onClick: () -> Unit) {
    val colors = mapColors()
    Surface(onClick = onClick, shape = Codex.pill, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(
            Modifier.heightIn(min = 40.dp).padding(start = 10.dp, top = 4.dp, end = 14.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            Icon(
                Icons.Default.PlayArrow, contentDescription = null,
                Modifier.size(20.dp).background(colors.route(route), CircleShape).padding(2.dp), tint = colors.land,
            )
            Text(route.name, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** The eras, to go from one to another without leaving the map. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EraSheet(maps: List<AtlasMap>, current: AtlasMap, onDismiss: () -> Unit, onPick: (AtlasMap) -> Unit) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surfaceContainerLow) {
        LazyColumn(
            state = rememberLazyListState((maps.indexOf(current) - 2).coerceAtLeast(0)),
            contentPadding = PaddingValues(start = Codex.space.m, end = Codex.space.m, bottom = Codex.space.xl),
        ) {
            items(maps, key = { it.era.key }) { m ->
                val on = m == current
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(if (on) colors.secondaryContainer else colors.surfaceContainerLow)
                        .clickable(role = Role.Button) { onPick(m) }
                        .semantics { selected = on }
                        .padding(horizontal = Codex.space.s, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Codex.space.m),
                ) {
                    EmblemTile(eraLook(m.era.key), size = 40.dp)
                    Column(Modifier.weight(1f)) {
                        Text(m.era.name, style = MaterialTheme.typography.titleSmall, color = if (on) colors.onSecondaryContainer else colors.onSurface)
                        Text(m.moment, style = MaterialTheme.typography.bodySmall, color = if (on) colors.onSecondaryContainer else colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
