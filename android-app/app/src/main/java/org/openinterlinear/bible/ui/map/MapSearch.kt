package org.openinterlinear.bible.ui.map

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.Normalizer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Atlas
import org.openinterlinear.bible.data.AtlasMap
import org.openinterlinear.bible.ui.theme.Codex

/** Something on the maps that can be found by its name: [key] is what it is chosen by, on the map of [era]. */
internal class Findable(val key: String, val era: String, val name: String, val about: String, words: String) {
    private val plain = plain("$name $about $words")
    private val start = plain(name)

    /** How well it fits what is looked for: 0 not at all, more if the name begins with it. */
    fun fits(looked: String) = if (start.startsWith(looked)) 3 else if (start.contains(" $looked")) 2 else if (plain.contains(looked)) 1 else 0

    companion object {
        private val MARKS = Regex("[\\u0300-\\u036f]")
        /** Without accents and capitals. Only Latin letters lose their marks: in the Indian scripts they are vowels. */
        fun plain(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(MARKS, "").lowercase().trim()
    }
}

private val LATE = setOf("jesus", "church")

/** All places, kingdoms and journeys, each on the map in front if it is there, otherwise on the first one that has it. */
internal fun Atlas.findables(current: AtlasMap, kingdom: String): List<Findable> {
    val order = listOf(current) + maps.filter { it != current }
    val out = ArrayList<Findable>()
    for (p in places.values) {
        // A place that only the New Testament names belongs on a map of its time.
        val late = p.refs.isNotEmpty() && p.refs.all { it.verseId >= 40_000_000 }
        val with = order.filter { m -> m.spots.any { it.place == p } || m.landmarks.any { it.place == p } }
        val on = with.firstOrNull { it == current || !late || it.era.key in LATE } ?: with.firstOrNull() ?: order.firstOrNull { m -> m.routes.any { r -> r.steps.any { it.place == p } } } ?: current
        out += Findable("place:${p.key}", on.era.key, p.name, p.today, p.key)
    }
    order.flatMap { m -> m.powers.map { m to it } }.distinctBy { it.second.name }.forEach { (m, p) -> out += Findable("power:${p.name}", m.era.key, p.name, kingdom + " · " + m.era.name, "") }
    for (m in order) for (r in m.routes) out += Findable("route:${r.key}", m.era.key, r.name, m.era.name, r.key)
    return out.sortedBy { Findable.plain(it.name) }
}

/** Finds a place, a kingdom or a journey by its name, also by what a place is called today. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MapSearch(atlas: Atlas, map: AtlasMap, onDismiss: () -> Unit, onPick: (era: String, key: String) -> Unit) {
    val kingdom = stringResource(R.string.atlas_kingdom)
    val all = remember(atlas, map, kingdom) { atlas.findables(map, kingdom) }
    var text by rememberSaveable { mutableStateOf("") }
    val found = remember(all, text) {
        val looked = Findable.plain(text)
        if (looked.isEmpty()) all else all.map { it to it.fits(looked) }.filter { it.second > 0 }.sortedByDescending { it.second }.map { it.first }
    }
    val field = remember { FocusRequester() }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxHeight(0.88f).imePadding()) {
            OutlinedTextField(
                text, { text = it }, Modifier.fillMaxWidth().padding(horizontal = Codex.space.l).focusRequester(field), singleLine = true, shape = Codex.pill,
                placeholder = { Text(stringResource(R.string.atlas_search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = if (text.isEmpty()) null else ({ IconButton({ text = "" }) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.family_close)) } }),
            )
            LaunchedEffect(Unit) { field.requestFocus() }
            if (found.isEmpty()) Text(stringResource(R.string.atlas_search_none), Modifier.padding(Codex.space.xl), style = MaterialTheme.typography.bodyMedium)
            LazyColumn(Modifier.padding(top = Codex.space.s), contentPadding = PaddingValues(bottom = Codex.space.xl)) {
                items(found, key = { it.key + it.era }) { f ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onPick(f.era, f.key) }.heightIn(min = 56.dp).padding(horizontal = Codex.space.l, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Codex.space.m),
                    ) {
                        val icon = when (f.key.substringBefore(':')) { "place" -> icon(Icons.Default.LocationOn); "route" -> icon(Icons.Default.PlayArrow); else -> painterResource(R.drawable.ic_layers) }
                        Icon(icon, contentDescription = null, Modifier.size(22.dp), tint = Codex.colors.rubric)
                        Column {
                            Text(f.name, style = MaterialTheme.typography.titleSmall)
                            Text(f.about, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun icon(v: ImageVector) = rememberVectorPainter(v)
