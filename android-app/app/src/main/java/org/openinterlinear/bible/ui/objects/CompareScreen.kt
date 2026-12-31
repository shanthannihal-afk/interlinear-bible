package org.openinterlinear.bible.ui.objects

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.BibleObject
import org.openinterlinear.bible.data.Difference
import org.openinterlinear.bible.data.ObjectStore
import org.openinterlinear.bible.data.ObjectStore.State
import org.openinterlinear.bible.three.Eye
import org.openinterlinear.bible.three.Mesh
import org.openinterlinear.bible.three.Shot
import org.openinterlinear.bible.three.cornersOf
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.FloatingCard
import org.openinterlinear.bible.ui.theme.FloatingRound
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.footEdges
import org.openinterlinear.bible.ui.theme.safeEdges
import org.openinterlinear.bible.ui.theme.steerable
import org.openinterlinear.bible.ui.theme.zoomByWheel
import org.openinterlinear.bible.ui.uiLanguage

/**
 * Two of the houses that were built for God side by side, at the same scale, and what was
 * different about them. It opens with [key] and the one that follows or went before it.
 */
@Composable
fun CompareScreen(container: AppContainer, key: String, onBack: () -> Unit, onOpenVerse: (Int) -> Unit) {
    val lang = uiLanguage()
    val store = container.objects
    val all by produceState<List<BibleObject>?>(null, lang) { value = store.objects(lang).filter { it.key in store.houses }.sortedBy { store.houses.indexOf(it.key) } }
    val table by produceState(emptyList<Difference>(), lang) { value = store.differences(lang) }
    val names by produceState(emptyList<String>(), lang) { value = store.houseNames(lang) }
    val states by store.states.collectAsStateWithLifecycle()
    // The two that are shown, the one chosen last at the end.
    var shown by rememberSaveable { mutableStateOf(listOf(if (key == "temple") "herod" else "temple", key)) }
    val houses = all
    if (houses == null || names.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val two = houses.filter { it.key in shown }
    if (two.size < 2) return
    val missing = two.firstOrNull { states[it.key] != State.Ready }
    if (missing != null) ToFetch(store, missing, states[missing.key], onBack)
    else key(two[0].key, two[1].key) { SideBySide(store, houses, houses.map { it.key }.zip(names).toMap(), two, table, onBack, onOpenVerse) { shown = listOf(shown.last(), it) } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SideBySide(
    store: ObjectStore, houses: List<BibleObject>, names: Map<String, String>, two: List<BibleObject>, table: List<Difference>,
    onBack: () -> Unit, onOpenVerse: (Int) -> Unit, onChoose: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val files = remember { two.map { store.file(it.key) } }
    val loaded = remember { Loaded3d() }
    val camera = remember { ObjectCamera(24f, 30f, 1.3f) }
    var opened by rememberSaveable { mutableStateOf(false) }
    var reading by rememberSaveable { mutableStateOf(false) }
    val lid = remember { Animatable(if (opened) 1f else 0f) }
    LaunchedEffect(opened) { lid.animateTo(if (opened) 1f else 0f, tween(1200)) }
    var card by remember { mutableStateOf(IntSize.Zero) }
    val night = Codex.colors.night || (Codex.colors.plain && MaterialTheme.colorScheme.surface == Color.Black)
    val backdrop = remember(night) { if (night) floatArrayOf(0.030f, 0.026f, 0.021f) else floatArrayOf(0.62f, 0.56f, 0.46f) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val low = maxHeight < LOW
        val maxText = maxHeight * if (low) 0.5f else 0.42f
        val covered = if (low) 0 else card.height
        fun eye(): Eye? {
            val first = loaded.mesh ?: return null
            val second = loaded.person ?: return null
            val (from, to) = cornersOf(first, second, besideIt(first, second))
            to[1] += max(raised(first), raised(second)) * lid.value
            return camera.eye(from, to, loaded.width, loaded.height, covered, if (low) card.width else 0)
        }
        val shot: () -> Shot? = {
            val eye = eye()
            val first = loaded.mesh
            val second = loaded.person
            if (eye == null || first == null || second == null) null
            else Shot(eye, backdrop, lid.value, person = besideIt(first, second), pair = true, lamps = camera.yaw)
        }
        val describe = stringResource(R.string.compare_picture, two[0].name, two[1].name)
        val left = stringResource(R.string.objects_turn_left)
        val right = stringResource(R.string.objects_turn_right)
        ObjectView(
            files, loaded, shot,
            Modifier.fillMaxSize()
                .semantics {
                    contentDescription = describe
                    customActions = listOf(
                        CustomAccessibilityAction(left) { camera.turnBy(scope, 45f); true },
                        CustomAccessibilityAction(right) { camera.turnBy(scope, -45f); true },
                    )
                }
                .turnByHand(camera, scope).zoomByWheel(camera) { by, _ -> camera.pinch(by, Offset.Zero, 0f) }.steerable(),
        )
        if (loaded.broken) Text(stringResource(R.string.objects_broken), Modifier.align(Alignment.Center).padding(48.dp), textAlign = TextAlign.Center)
        else if (!loaded.drawn) CircularProgressIndicator(Modifier.align(Alignment.Center))
        else NamesOver(two.map { names.getValue(it.key) }, ::eye) {
            val first = loaded.mesh
            val second = loaded.person
            if (first == null || second == null) emptyList()
            else listOf(
                floatArrayOf((first.low[0] + first.high[0]) / 2, first.high[1] + raised(first) * lid.value, 0f),
                besideIt(first, second).let { floatArrayOf((second.low[0] + second.high[0]) / 2 + it[0], second.high[1] + raised(second) * lid.value, it[2]) },
            )
        }

        Column(
            Modifier.align(Alignment.BottomEnd).offset { IntOffset(0, if (low) 0 else -card.height) }
                .windowInsetsPadding(footEdges(above = !low)).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            if (camera.touched) FloatingRound(painterResource(R.drawable.ic_fit), stringResource(R.string.objects_home)) { camera.home(scope) }
            FloatingRound(rememberVectorPainter(Icons.Default.Add), stringResource(R.string.family_zoom_in)) { camera.zoomBy(scope, 1.5f) }
            FloatingRound(painterResource(R.drawable.ic_remove), stringResource(R.string.family_zoom_out)) { camera.zoomBy(scope, 1 / 1.5f) }
        }

        Box(
            Modifier.align(if (low) Alignment.BottomStart else Alignment.BottomCenter)
                .onSizeChanged { card = it }.windowInsetsPadding(footEdges())
                .widthIn(max = if (low) 380.dp else 640.dp).fillMaxWidth().padding(10.dp),
        ) {
            FloatingCard {
                Column(Modifier.padding(start = Codex.space.l, end = Codex.space.xs, top = Codex.space.xs, bottom = Codex.space.m)) {
                    val toggle = stringResource(if (reading) R.string.atlas_less else R.string.compare_table)
                    Row(Modifier.clickable(onClickLabel = toggle) { reading = !reading }, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                            Text(stringResource(R.string.compare_table), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.compare_scale), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { reading = !reading }, Modifier.size(48.dp)) {
                            Icon(if (reading) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp, contentDescription = toggle, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (reading) Differences(two, houses.map { it.key }, table, maxText, onOpenVerse, Modifier.weight(1f, fill = false))
                    else FlowRow(
                        Modifier.padding(top = Codex.space.xs, end = Codex.space.m),
                        horizontalArrangement = Arrangement.spacedBy(Codex.space.s), verticalArrangement = Arrangement.spacedBy(Codex.space.s),
                    ) {
                        for (h in houses) Pill(names.getValue(h.key), { if (h !in two) onChoose(h.key) }, emphasized = h in two)
                        Pill(
                            stringResource(if (opened) R.string.objects_close else R.string.objects_open),
                            {
                                opened = !opened
                                // Round to the side that is open, and high enough to look over the walls.
                                if (opened) camera.move(scope, if (two.any { it.inside != null }) 58f else camera.yaw, max(camera.pitch, 56f), millis = 1200)
                                else camera.home(scope)
                            },
                            icon = painterResource(R.drawable.ic_inside), emphasized = opened,
                        )
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth()
                .windowInsetsPadding(safeEdges().only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            FloatingRound(rememberVectorPainter(Icons.AutoMirrored.Filled.ArrowBack), stringResource(R.string.action_back), onClick = onBack)
            Surface(Modifier.weight(1f, fill = false), shape = Codex.pill, color = MaterialTheme.colorScheme.surfaceContainerLow, shadowElevation = 4.dp) {
                Box(Modifier.heightIn(min = 46.dp).padding(horizontal = 18.dp, vertical = 4.dp), contentAlignment = Alignment.CenterStart) {
                    Text(stringResource(R.string.compare_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Row by row what was different: the matter, then the two houses beside each other with the verses that tell it. */
@Composable
private fun Differences(two: List<BibleObject>, order: List<String>, table: List<Difference>, maxText: Dp, onOpenVerse: (Int) -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    // The names stay above their columns while the rows move.
    Row(Modifier.padding(end = Codex.space.m, bottom = Codex.space.s), horizontalArrangement = Arrangement.spacedBy(Codex.space.m)) {
        for (item in two) Text(item.name, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleSmall)
    }
    Column(modifier.heightIn(max = maxText).verticalScroll(rememberScrollState()).padding(end = Codex.space.m)) {
        for (d in table) {
            HorizontalDivider(Modifier.padding(bottom = Codex.space.s), color = colors.outlineVariant)
            Eyebrow(d.matter)
            Row(Modifier.padding(top = Codex.space.xs, bottom = Codex.space.s), horizontalArrangement = Arrangement.spacedBy(Codex.space.m)) {
                for (item in two) {
                    val cell = d.houses[order.indexOf(item.key)]
                    Column(Modifier.weight(1f)) {
                        Text(cell.text, style = MaterialTheme.typography.bodyMedium)
                        for (r in cell.refs) Text(
                            r.label, Modifier.clickable { onOpenVerse(r.verseId) }.padding(vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium, color = colors.primary,
                        )
                    }
                }
            }
        }
        Eyebrow(stringResource(R.string.objects_sources), Modifier.padding(top = Codex.space.l, bottom = Codex.space.xs))
        for (s in two.flatMap { it.sources }.distinct()) Text(s, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }
}

/** [names] that float over the tops of what they name, [places] in the world, wherever these are on the picture. */
@Composable
private fun NamesOver(names: List<String>, eye: () -> Eye?, places: () -> List<FloatArray>) {
    val bar = safeEdges().asPaddingValues().calculateTopPadding() + 58.dp // the buttons at the top
    Layout({
        for (name in names) NameTag(name)
    }) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val gap = 6.dp.roundToPx()
        val tags = measurables.map { it.measure(Constraints(maxWidth = (width / 2 - gap).coerceAtLeast(0))) }
        // Read while placing: the names follow the turning models without being drawn anew.
        layout(width, height) {
            val from = eye() ?: return@layout
            val at = places().map { from.onPicture(it[0], it[1], it[2], width, height) ?: return@layout }
            if (at.size != tags.size) return@layout
            val x = at.zip(tags) { p, t -> p.x - t.width / 2f }.toMutableList()
            val y = at.zip(tags) { p, t -> p.y - t.height - gap * 2 }
            // Where two would cover each other they give way to both sides.
            for (b in 1 until tags.size) {
                val a = if (at[b].x >= at[b - 1].x) b - 1 else b
                val c = if (a == b) b - 1 else b
                val over = x[a] + tags[a].width + gap - x[c]
                if (over > 0 && abs(y[a] - y[c]) < max(tags[a].height, tags[c].height)) {
                    x[a] -= over / 2
                    x[c] += over / 2
                }
            }
            for ((i, t) in tags.withIndex()) t.place(x[i].roundToInt().coerceIn(0, max(0, width - t.width)), y[i].roundToInt().coerceIn(bar.roundToPx(), max(bar.roundToPx(), height - t.height)))
        }
    }
}

/** Where [second] stands: to the right of [first], with a lane between them. */
private fun besideIt(first: Mesh, second: Mesh): FloatArray {
    val lane = 0.14f * max(first.high[0] - first.low[0], second.high[0] - second.low[0])
    return floatArrayOf(first.high[0] + lane - second.low[0], 0f, 0f, 0f)
}
