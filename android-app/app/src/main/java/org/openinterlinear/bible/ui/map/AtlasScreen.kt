package org.openinterlinear.bible.ui.map

import android.content.Context
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Atlas
import org.openinterlinear.bible.data.AtlasMap
import org.openinterlinear.bible.data.AtlasPlace
import org.openinterlinear.bible.data.AtlasRoute
import org.openinterlinear.bible.data.MapBox
import org.openinterlinear.bible.data.MapWorld
import org.openinterlinear.bible.data.Mercator
import org.openinterlinear.bible.ui.eraLook
import org.openinterlinear.bible.ui.family.treeColors
import org.openinterlinear.bible.ui.guide.RefChips
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.EmblemTile
import org.openinterlinear.bible.ui.theme.SegmentedToggle
import org.openinterlinear.bible.ui.uiLanguage

/** Which world to draw: that of the Bible, today's, or today's borders over the Bible's. */
enum class MapMode { THEN, BOTH, NOW }

private const val JERUSALEM = "jerusalem"

/** A map less high than this is on a phone held sideways. */
private val LOW = 480.dp

/** Over whole continents no one length is right, so there is no scale bar below this zoom. */
private const val SCALE_BAR_FROM = 3f

/** The main places are marked from this zoom, and the smaller ones from the next. */
private const val MAIN_FROM = 3f
private const val MINOR_FROM = 11f

/** Natural Earth ranks the countries' names by the zoom of a web map, 256 dp wide for the whole world. */
private fun countryLevel(zoom: Float) = log2(zoom * 360 / 256) + 1.6f

/** Whether anything with a name can be seen, or the reader is out in an empty part of the world. */
private fun Atlas.hasNamesIn(part: MapBox, zoom: Float, map: AtlasMap, mode: MapMode): Boolean {
    if (map.spots.any { zoom > (if (it.main) MAIN_FROM else MINOR_FROM) && part.contains(it.place.x, it.place.y) }) return true
    if (mode != MapMode.THEN && countryLevel(zoom).let { level -> countries.any { it.rank <= level && part.contains(it.x, it.y) } }) return true
    if (mode == MapMode.NOW) return false
    return map.peoples.any { part.contains(it.x, it.y) } || map.elsewhere.any { part.contains(it.x, it.y) } ||
        map.powers.any { p -> part.contains(p.x, p.y) || p.rings.any { it.contains(part.centerX, part.centerY) } }
}

/** Where a land's name may go instead when its own spot is taken: steps across and down. */
private val NEARBY = listOf(0 to 0, 0 to -1, 0 to 1, -1 to 0, 1 to 0, 0 to -2, 0 to 2, -1 to -1, 1 to -1, -1 to 1, 1 to 1, -2 to 0, 2 to 0, 0 to -3, 0 to 3, -1 to -3, 1 to 3, -1 to 3, 1 to -3)

/** Where the map was left, and whether it was following a journey, so coming back from a verse finds it there. */
private class CameraPlace(val saved: List<Float>?) {
    var camera: MapCamera? = null

    companion object {
        val Saver = listSaver<CameraPlace, Float>(
            save = { p -> p.camera?.takeIf { it.placed }?.let { listOf(it.scale, it.x, it.y, if (it.free) 1f else 0f) } ?: p.saved.orEmpty() },
            restore = { CameraPlace(it.takeIf { place -> place.size == 4 }) },
        )
    }
}

/**
 * "Maps, then and now": the world of each era of Bible history, from the whole earth down
 * to a village, with today's borders over it. [era] is where to start; [place] is a place
 * to show (from a book's own map), [route] a journey to set out on. The map has the whole
 * screen; its buttons and cards float over it.
 */
@Composable
fun AtlasScreen(container: AppContainer, era: String?, place: String?, route: String?, onBack: () -> Unit, onOpenVerse: (Int) -> Unit) {
    val lang = uiLanguage()
    val atlas by produceState<Atlas?>(null, lang) { value = container.repository.atlas(lang) }
    val world by produceState<MapWorld?>(null) { value = container.repository.mapWorld() }
    var eraKey by rememberSaveable { mutableStateOf(era) }
    var mode by rememberSaveable { mutableStateOf(MapMode.BOTH) }
    // "place:…", "route:…" or "event:…"
    var selected by rememberSaveable { mutableStateOf(place?.let { "place:$it" } ?: route?.let { "route:$it" }) }
    var legend by rememberSaveable { mutableStateOf(false) }
    var eras by rememberSaveable { mutableStateOf(false) }
    var layers by rememberSaveable { mutableStateOf(false) }
    val settings by container.settings.state.collectAsStateWithLifecycle()
    var open by rememberSaveable { mutableStateOf(false) }
    val density = LocalDensity.current.density
    val camera = remember { MapCamera(density) }
    val left = rememberSaveable(saver = CameraPlace.Saver) { CameraPlace(null) }
    left.camera = camera
    val scope = rememberCoroutineScope()
    // The journey just chosen, which starts by itself; not one that is only shown again.
    var arrived by rememberSaveable { mutableStateOf(false) }
    var starting by remember { mutableStateOf(route.takeIf { !arrived }) }
    LaunchedEffect(Unit) { arrived = true }
    val context = LocalContext.current

    Box(Modifier.fillMaxSize().background(mapColors().land)) {
        val a = atlas
        val w = world
        if (a == null || w == null) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
            return@Box
        }
        val map = a.maps.firstOrNull { it.era.key == eraKey } ?: a.maps.first { it.era.key == "jesus" }
        val spot = selected?.removePrefixOrNull("place:")?.let { a.places[it] }
        val journey = selected?.removePrefixOrNull("route:")?.let { key -> map.routes.firstOrNull { it.key == key } }
        val event = selected?.removePrefixOrNull("event:")?.let { key -> map.elsewhere.firstOrNull { it.key == key } }
        val player = journey?.let { r -> rememberSaveable(r, saver = JourneyPlayer.saver(r, camera)) { JourneyPlayer(r, camera) } }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            // On a phone held sideways the card stands beside the map's middle, not over it.
            val low = maxHeight < LOW
            AtlasCanvas(a, map, w, camera, mode, selected, player, lang, onSelect = { key ->
                val stop = key?.removePrefixOrNull("step:")?.toInt()
                // The first tap beside the open layers only closes them; a stray one on the map does not end a journey.
                if (key == null && layers) layers = false
                else if (stop != null) player?.goTo(scope, stop) else if (key != null || player == null) selected = key
            })
            // The clock stays readable over the map.
            val haze = mapColors().land
            Box(
                Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars.add(WindowInsets(top = 20.dp)))
                    .background(Brush.verticalGradient(0f to haze.copy(alpha = 0.85f), 0.5f to haze.copy(alpha = 0.6f), 1f to haze.copy(alpha = 0f))),
            )

            val lost by remember(a, map, mode) { derivedStateOf { camera.view.width > 0 && !a.hasNamesIn(camera.open, camera.zoom, map, mode) } }
            val astray by remember(player) { derivedStateOf { player != null && player.started && camera.free && !camera.open.contains(player.x, player.y) } }
            val middle = Modifier.align(Alignment.Center).padding(horizontal = 64.dp).offset { IntOffset(0, (camera.above - camera.covered) / 2) }
            val home = a.places[JERUSALEM]
            if (player?.started == true) {
                if (astray) WayBack(journey.steps[player.step].name, player.x, player.y, camera, middle) { player.find(scope) }
            } else if (home != null && lost) {
                WayBack(home.name, home.x, home.y, camera, middle) { camera.flyTo(scope, map.home) }
            }
            fun move(to: MapCamera.() -> Unit) { camera.free = true; camera.to() }

            // The card's height, or beside a journey on a sideways phone its width.
            fun cover(card: IntSize) = camera.cover(if (low) 0 else card.height, if (low && player != null) card.width else 0)
            var card by remember { mutableStateOf(IntSize.Zero) }
            LaunchedEffect(low, player != null) { cover(card) }
            val maxText = maxHeight * if (low) 0.42f else 0.28f
            Column(
                Modifier.align(Alignment.BottomEnd).offset { IntOffset(0, if (low) 0 else -camera.covered) }
                    .then(if (low) Modifier.navigationBarsPadding() else Modifier).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(Codex.space.s),
            ) {
                MapButton(rememberVectorPainter(Icons.Default.Add), stringResource(R.string.family_zoom_in)) { move { zoomTo(scope, 2f) } }
                MapButton(painterResource(R.drawable.ic_remove), stringResource(R.string.family_zoom_out)) { move { zoomTo(scope, 0.5f) } }
            }
            Box(
                Modifier.align(if (low) Alignment.BottomStart else Alignment.BottomCenter)
                    .padding(top = with(LocalDensity.current) { camera.above.toDp() })
                    .widthIn(max = if (low) 340.dp else 560.dp).fillMaxWidth()
                    .onSizeChanged { card = it; cover(it) }
                    .navigationBarsPadding().padding(10.dp),
            ) {
                val close = { selected = null }
                when {
                    spot != null -> PlaceCard(spot, a, lang, close, onOpenVerse)
                    player != null -> JourneyCard(
                        player, lang, scope, maxText, settings.journeyStory,
                        { shown -> container.settings.update { it.copy(journeyStory = shown) } }, onOpenVerse,
                    )
                    event != null -> TextCard(event.name, stringResource(R.string.atlas_elsewhere), event.note, close)
                    else -> EraCard(a, map, mode, open, { open = it }) { r ->
                        selected = "route:${r.key}"
                        starting = r.key
                    }
                }
            }

            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                Row(
                    Modifier.fillMaxWidth().onSizeChanged { camera.cover(top = it.height) }
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Codex.space.s),
                ) {
                    MapButton(rememberVectorPainter(Icons.AutoMirrored.Filled.ArrowBack), stringResource(R.string.action_back), onClick = onBack)
                    Box(Modifier.weight(1f)) {
                        MapTitle(map, journey, onClick = { layers = false; eras = true }, onEnd = { selected = null })
                    }
                    MapButton(painterResource(R.drawable.ic_layers), stringResource(R.string.atlas_legend), selected = layers) { layers = !layers }
                }
                if (layers) LayersCard(
                    mode, { mode = it },
                    onWorld = { layers = false; move { flyTo(scope, MapBox.WORLD) } },
                    onHome = { layers = false; move { flyTo(scope, map.home) } },
                    onLegend = { layers = false; legend = true },
                )
            }
        }
        if (eras) EraSheet(a.maps, map, onDismiss = { eras = false }) { m ->
            eras = false
            if (m != map) {
                // The map moves to where the new era's story happens. But when the reader has
                // zoomed out, it stays put, so empires can be compared from one era to the next.
                val stay = camera.zoomedOutFrom(map.home, m.home)
                eraKey = m.era.key
                if (journey != null || event != null || (spot != null && m.spots.none { it.place == spot })) selected = null
                if (!stay) camera.flyTo(scope, m.home)
            }
        }
        LaunchedEffect(camera.view, camera.covered) {
            if (camera.view.width == 0 || camera.placed) return@LaunchedEffect
            camera.placed = true
            val s = left.saved
            when {
                s != null -> {
                    camera.scale = s[0]; camera.x = s[1]; camera.y = s[2]; camera.free = s[3] != 0f; camera.clamp()
                    // The window may have another shape now: the traveller stays in view.
                    if (player != null && !camera.free) scope.launch {
                        withFrameNanos { } // until its card has its size
                        withFrameNanos { }
                        if (player.started) player.find(scope) else player.whole(scope)
                    }
                }
                spot != null -> { camera.show(map.home); camera.flyTo(scope, max(camera.scale, 24f * density), spot.x, spot.y) }
                else -> camera.show(map.home)
            }
        }
        // A journey is first shown whole; then the traveller sets out.
        LaunchedEffect(player) {
            if (player == null || starting != player.route.key) return@LaunchedEffect
            starting = null
            withFrameNanos { } // until its card has its size
            withFrameNanos { }
            player.whole(scope)
            if (context.wantsStillness()) return@LaunchedEffect
            delay(2400)
            if (!player.started && !camera.free) player.play(scope)
        }
        DisposableEffect(player) { onDispose { player?.pause() } }
        LifecycleEventEffect(Lifecycle.Event.ON_STOP) { player?.pause() }
        val view = LocalView.current
        DisposableEffect(player?.playing) {
            view.keepScreenOn = player?.playing == true
            onDispose { view.keepScreenOn = false }
        }
        // A card may cover what was just tapped.
        LaunchedEffect(selected, camera.covered) {
            if (!camera.placed) return@LaunchedEffect
            if (spot != null) camera.reveal(scope, spot.x, spot.y)
            if (event != null) camera.reveal(scope, event.x, event.y)
            // An opened card may cover the traveller; once it has its size, the map makes way.
            if (player != null && player.started && !camera.free) {
                delay(200)
                player.find(scope)
            }
        }
    }
    if (legend) Legend(onDismiss = { legend = false })
}

/** Whether nothing should start moving by itself: a screen reader is on, or the phone's animations are off. */
private fun Context.wantsStillness() =
    getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true ||
        Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

private fun String.removePrefixOrNull(prefix: String) = if (startsWith(prefix)) removePrefix(prefix) else null

/** A round button that floats over the map. */
@Composable
private fun MapButton(icon: Painter, label: String, selected: Boolean = false, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick, Modifier.size(46.dp), shape = CircleShape, shadowElevation = 4.dp,
        color = if (selected) colors.secondaryContainer else colors.surfaceContainerLow,
        contentColor = if (selected) colors.onSecondaryContainer else colors.onSurface,
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = label) }
    }
}

/** Which map this is: its era and moment, or the journey and its era. A tap opens the list of eras. */
@Composable
private fun MapTitle(map: AtlasMap, journey: AtlasRoute?, onClick: () -> Unit, onEnd: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = Codex.pill, color = colors.surfaceContainerLow, contentColor = colors.onSurface, shadowElevation = 4.dp) {
        Row(Modifier.heightIn(min = 46.dp).padding(start = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            if (LocalDensity.current.fontScale < LARGE_TEXT) EmblemTile(eraLook(map.era.key), size = 34.dp)
            Column(Modifier.weight(1f, fill = false).padding(start = 8.dp, top = 4.dp, bottom = 4.dp)) {
                Text(journey?.name ?: map.era.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (journey != null) map.era.name else map.moment, style = MaterialTheme.typography.labelSmall, color = Codex.colors.rubric,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (journey == null) Icon(Icons.Default.ArrowDropDown, contentDescription = null, Modifier.padding(start = 2.dp, end = 10.dp), tint = colors.onSurfaceVariant)
            else IconButton(onClick = onEnd, Modifier.size(44.dp)) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.family_close), Modifier.size(20.dp))
            }
        }
    }
}

/** What is drawn on the map, and two ways to see more of it. */
@Composable
private fun LayersCard(mode: MapMode, onMode: (MapMode) -> Unit, onWorld: () -> Unit, onHome: () -> Unit, onLegend: () -> Unit) {
    // Under its button; where the screen is wide, no wider than it needs to be.
    Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(horizontal = 10.dp).widthIn(max = 400.dp)) {
        MapCard {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = Codex.space.s)) {
                SegmentedToggle(
                    listOf(
                        MapMode.THEN to stringResource(R.string.atlas_then),
                        MapMode.BOTH to stringResource(R.string.atlas_both),
                        MapMode.NOW to stringResource(R.string.atlas_now),
                    ),
                    mode, onMode,
                    Modifier.fillMaxWidth().padding(horizontal = Codex.space.m, vertical = Codex.space.xs),
                )
                LayersRow(painterResource(R.drawable.ic_globe), stringResource(R.string.atlas_world), onWorld)
                LayersRow(painterResource(R.drawable.ic_fit), stringResource(R.string.atlas_home), onHome)
                LayersRow(rememberVectorPainter(Icons.Default.Info), stringResource(R.string.atlas_legend), onLegend)
            }
        }
    }
}

@Composable
private fun LayersRow(icon: Painter, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 46.dp).padding(horizontal = Codex.space.l),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Codex.space.m),
    ) {
        Icon(icon, contentDescription = null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

/** For a reader out in the desert or the ocean: which way Jerusalem is and how far, and a way back. On a journey, to the traveller. */
@Composable
private fun WayBack(name: String, x: Float, y: Float, camera: MapCamera, modifier: Modifier, onClick: () -> Unit) {
    val km = Mercator.distanceKm(Mercator.lat(camera.y), camera.x.toDouble(), Mercator.lat(y), x.toDouble())
    val turn = Math.toDegrees(atan2((x - camera.x).toDouble(), (camera.y - y).toDouble())).toFloat()
    Surface(modifier, shape = Codex.pill, color = MaterialTheme.colorScheme.surfaceContainerLow, shadowElevation = 4.dp) {
        Row(
            Modifier.clickable(onClick = onClick)
                .heightIn(min = 48.dp).padding(start = 12.dp, top = 4.dp, end = 18.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            Icon(painterResource(R.drawable.ic_toward), contentDescription = null, Modifier.size(20.dp).rotate(turn), tint = Codex.colors.rubric)
            Text(
                name + " · " + stringResource(R.string.atlas_km, NumberFormat.getIntegerInstance().format((km / 10).roundToInt() * 10)),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

/** What may be under a finger: its key and where it was drawn. */
private class Hit(val key: String, val at: Offset, var label: Rect? = null)

@Composable
private fun AtlasCanvas(
    atlas: Atlas, map: AtlasMap, world: MapWorld, camera: MapCamera, mode: MapMode, selected: String?, player: JourneyPlayer?, lang: String,
    onSelect: (String?) -> Unit,
) {
    val colors = mapColors()
    val branches = treeColors()
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val painter = remember { MapPainter() }
    val picture = rememberMapPicture()
    // While the map zooms its picture is only stretched; once it rests, it is drawn sharp.
    var restingScale by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(camera) { snapshotFlow { camera.scale }.collectLatest { delay(80); restingScale = it } }
    val space = remember { LabelSpace() }
    val hits = remember { ArrayList<Hit>() }
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val halo = colors.land.copy(alpha = 0.88f)
    val eventColor = Codex.colors.hebrew
    val styles = remember(scheme, colors.dark) { AtlasStyles(scheme.onSurface) }
    val texts = remember(atlas, map, styles) { HashMap<String, TextLayoutResult>() }
    val countryNames = remember(lang) {
        val locale = Locale.forLanguageTag(lang)
        atlas.countries.associate { it.code to Locale.Builder().setRegion(it.code).build().getDisplayCountry(locale) }
    }
    val km = stringResource(R.string.atlas_km)
    val description = stringResource(
        R.string.atlas_description,
        map.moment,
        (map.powers.map { it.name } + map.peoples.map { it.name } + map.spots.filter { it.main }.map { it.place.name }).joinToString(", "),
    )
    val then = mode != MapMode.NOW
    val now = mode != MapMode.THEN
    val selectedPlace = selected?.removePrefixOrNull("place:")
    val selectedRoute = player?.route?.key
    val walker = painterResource(R.drawable.ic_walk)
    val ship = painterResource(R.drawable.ic_ship)
    val select by rememberUpdatedState(onSelect)

    Canvas(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .background(colors.sea)
            .onSizeChanged { camera.view = it; if (camera.placed) camera.clamp() }
            .semantics { contentDescription = description }
            .mapGestures(camera, scope)
            .pointerInput(camera) {
                detectTapGestures(
                    onDoubleTap = { camera.zoomTo(scope, 2f, it) },
                    onTap = { tap ->
                        val hit = hits.lastOrNull { it.label?.contains(tap) == true }
                            ?: hits.minByOrNull { (it.at - tap).getDistance() }?.takeIf { (it.at - tap).getDistance() < 28.dp.toPx() }
                        select(hit?.key)
                    },
                )
            },
    ) {
        val cam = camera
        if (!cam.placed) return@Canvas
        val seen = cam.visible
        val zoom = cam.zoom
        /** The width at which a name goes on to a second line, which grows with the reader's text size. */
        fun ems(style: TextStyle, n: Float) = (style.fontSize.toPx() * n).roundToInt()
        fun text(key: String, value: String, style: TextStyle, width: Int = Constraints.Infinity) = texts.getOrPut(key) {
            fun lines(within: Int) = measurer.measure(value, style, overflow = TextOverflow.Clip, constraints = Constraints(maxWidth = within))
            val t = lines(width)
            // A long word (Tamil has many) makes the name wider; it is never broken in two.
            val word = ceil(t.multiParagraph.intrinsics.minIntrinsicWidth).toInt()
            if (word <= width) t else lines(word)
        }
        val touring = player?.started == true
        picture.draw(this, cam, listOf(map, mode, selectedRoute, touring, colors, world), restingScale) { f ->
            drawRect(colors.land)
            val part = f.visible
            val far = f.scale / density
            if (then) for (p in map.powers) if (p.box.overlaps(part)) painter.power(this, p.rings, f, colors.tone(p.tone), colors.dark)
            painter.water(this, world, f, colors)
            if (now) painter.lines(this, world.borders, f, colors.border, if (far < 4f) 0.5f else 0.9f, if (then) 0.6f else 0.85f)
            for (r in map.routes.sortedBy { it.key == selectedRoute }) {
                val own = r.key == selectedRoute
                if (!r.way.line.box.overlaps(part) || !(own || (then && far > 3f))) continue
                route(r, f, painter, colors, alpha = if (selectedRoute == null || (own && !touring)) 1f else if (own) 0.5f else 0.2f)
            }
        }
        if (touring) travelled(player, cam.frame(), painter, colors)

        // Marks and names, the most important first; one that would cover another is left out.
        val low = size.height < LOW.toPx()
        val top = cam.above.toFloat()
        val foot = size.height - cam.covered
        val header = Rect(0f, 0f, size.width, top)
        val buttons = Rect(size.width - 62.dp.toPx(), foot - (if (low) 128 else 114).dp.toPx(), size.width, foot)
        val scaleBar = Rect(0f, top, 112.dp.toPx(), top + 32.dp.toPx())
        space.reset(size.width, foot, header, buttons, if (zoom < SCALE_BAR_FROM) Rect.Zero else scaleBar)
        hits.clear()
        val spots = ArrayList<Triple<AtlasPlace, Boolean, Hit>>()
        val r = 3.4.dp.toPx()
        fun mark(at: Offset, half: Float) = Rect(at.x - half, at.y - half, at.x + half, at.y + half)
        fun spot(p: AtlasPlace, main: Boolean, must: Boolean) {
            val at = cam.screen(p.x, p.y)
            if (at.x < 0 || at.y < 0 || at.x > size.width || at.y > size.height) return
            val size = if (must) r * 1.7f else if (main) r * 1.15f else r * 0.85f
            // Places on top of each other from this far away are shown when zoomed in.
            if (!space.claim(mark(at, size + (if (main) 0f else 2.dp.toPx()))) && !must) return
            drawCircle(colors.land, size + 1.6.dp.toPx(), at)
            drawCircle(if (must) scheme.primary else scheme.onSurface, size, at)
            if (must) drawCircle(scheme.primary, size + 5.dp.toPx(), at, style = Stroke(2.dp.toPx()))
            val hit = Hit("place:${p.key}", at)
            hits += hit
            spots += Triple(p, main, hit)
        }
        // The stops of a journey, where the traveller is or is going first.
        val stops = ArrayList<Pair<JourneyMark, Hit>>()
        fun here(m: JourneyMark) = player?.step in m.steps
        if (player != null) for (m in player.marks.sortedByDescending { here(it) }) {
            val at = cam.screen(m.x, m.y)
            if (at.x < 0 || at.y < 0 || at.x > size.width || at.y > size.height) continue
            val color = colors.route(player.route)
            val half = r * if (here(m)) 1.7f else 1.25f
            if (!space.claim(mark(at, half)) && !here(m)) continue
            drawCircle(color, half + 2.dp.toPx(), at)
            // Hollow until the traveller has been there.
            if (touring && m.steps.first() > player.step) drawCircle(colors.land, half, at)
            if (here(m)) drawCircle(colors.land, half * 0.45f, at)
            // A place passed twice is meant as the visit still to come.
            val hit = Hit("step:${m.steps.firstOrNull { it > player.step } ?: m.steps.last()}", at)
            hits += hit
            stops += m to hit
        }
        val passed = player?.places.orEmpty()
        atlas.places[selectedPlace]?.let { spot(it, main = true, must = true) }
        if (zoom > MAIN_FROM) for (s in map.spots) if (s.main && s.place.key != selectedPlace && s.place.key !in passed) spot(s.place, main = true, must = false)
        if (zoom > MINOR_FROM) for (s in map.spots) if (!s.main && s.place.key != selectedPlace && s.place.key !in passed) spot(s.place, main = false, must = false)

        /** A name at its place on the map, over a soft edge in the land's colour. */
        fun DrawScope.name(t: TextLayoutResult, at: Offset, color: Color) {
            drawText(t, color = halo, topLeft = at, drawStyle = Stroke(3.2.dp.toPx(), join = StrokeJoin.Round))
            // The outline style would otherwise stay on for the name itself.
            drawText(t, color = color, topLeft = at, drawStyle = Fill)
        }
        fun centered(t: TextLayoutResult, at: Offset, color: Color, alpha: Float = 1f): Boolean {
            val top = Offset(at.x - t.size.width / 2f, at.y - t.size.height / 2f)
            val box = Rect(top, Size(t.size.width.toFloat(), t.size.height.toFloat()))
            if (!space.fits(box)) return false
            space.take(box)
            name(t, top, color.copy(alpha = alpha))
            return true
        }
        /** Beside its mark: right, left, below or above, whichever is free; [under] a traveller standing on it. */
        fun beside(t: TextLayoutResult, at: Offset, color: Color, must: Boolean, under: Boolean = false): Rect? {
            val gap = r + 4.dp.toPx() + if (under) 3.dp.toPx() else 0f
            val w = t.size.width.toFloat()
            val h = t.size.height.toFloat()
            val sides = listOf(
                Offset(at.x + gap, at.y - h / 2), Offset(at.x - gap - w, at.y - h / 2),
                Offset(at.x - w / 2, at.y + gap * 0.7f), Offset(at.x - w / 2, at.y - gap * 0.7f - h),
            ).map { Rect(it, Size(w, h)) }.let { if (under) listOf(it[2], it[0], it[1], it[3]) else it }
            val box = sides.firstOrNull { space.fits(it) } ?: if (must) sides.firstOrNull { space.readable(it) } ?: sides.first() else return null
            space.take(box)
            name(t, box.topLeft, color)
            return box
        }
        /** On today's map a place goes by today's name. */
        fun nameOf(p: AtlasPlace) = if (then) p.name else p.today.substringBefore(',').substringBefore(';').substringBefore(" (")
        fun label(s: Triple<AtlasPlace, Boolean, Hit>) {
            val (p, main, hit) = s
            val must = p.key == selectedPlace
            val t = text("p$then$main$must${p.key}", nameOf(p), if (must) styles.selected else if (main) styles.main else styles.minor)
            hit.label = beside(t, hit.at, if (must) scheme.primary else scheme.onSurface, must)
        }
        spots.firstOrNull { it.first.key == selectedPlace }?.let { label(it) }
        for ((m, hit) in stops) {
            val on = here(m)
            val t = text("j$then$on${m.steps.first()}$selectedRoute", m.place?.let { nameOf(it) } ?: m.name, if (on) styles.selected else styles.main)
            hit.label = beside(t, hit.at, if (on) colors.ink(colors.route(player!!.route)) else scheme.onSurface, on, under = touring && on)
        }

        if (then) {
            for (p in map.powers.sortedByDescending { it.box.width * it.box.height }) {
                val extent = max(p.box.width, p.box.height) * cam.scale
                if (!p.box.overlaps(seen) || extent < 34.dp.toPx()) continue
                val big = extent > 150.dp.toPx()
                val t = text("w$big${p.name}", p.name, if (big) styles.power else styles.smallPower, ems(styles.power, 8.3f))
                val ink = colors.ink(colors.tone(p.tone))
                // At its own spot, or if a town is there, a little way off but still on its land.
                val at = cam.screen(p.x, p.y)
                val h = t.size.height * 0.8f
                val w = t.size.width * 0.45f
                val done = NEARBY.any { (dx, dy) ->
                    val spot = Offset(at.x + dx * w, at.y + dy * h)
                    val own = (dx == 0 && dy == 0) || p.rings.any { it.contains(cam.x + (spot.x - cam.screenX(cam.x)) / cam.scale, cam.y + (spot.y - cam.screenY(cam.y)) / cam.scale) }
                    own && centered(t, spot, ink)
                } || (p.rings.size > 1 && p.rings.any { centered(t, cam.screen(it.box.centerX, it.box.centerY), ink) })
                // Close in, the name's own spot may be off the screen: say whose land this is anyway.
                if (!done && !seen.contains(p.x, p.y) && p.rings.any { it.contains(cam.x, cam.y) }) {
                    centered(t, Offset(size.width / 2, top + t.size.height), ink)
                }
            }
            for (p in map.peoples) {
                val color = when (p.branch) { "shem" -> branches.shem; "ham" -> branches.ham; else -> branches.japheth }
                centered(text("n${p.name}", p.name, styles.people, ems(styles.people, 8.5f)), cam.screen(p.x, p.y), color)
            }
        }
        for (s in spots) if (s.second && s.first.key != selectedPlace) label(s)
        if (then) for (e in map.elsewhere) {
            val at = cam.screen(e.x, e.y)
            if (at.x < 0 || at.y < 0 || at.x > size.width || at.y > size.height) continue
            val on = selected == "event:${e.key}"
            val half = if (on) 5.5.dp.toPx() else 4.dp.toPx()
            if (!space.claim(mark(at, half)) && !on) continue
            diamond(at, half + 1.6.dp.toPx(), colors.land)
            diamond(at, half, eventColor)
            val hit = Hit("event:${e.key}", at)
            hits += hit
            hit.label = beside(text("e$on${e.key}", e.name, if (on) styles.selected else styles.event), at, eventColor, on)
        }
        if (now) {
            val level = countryLevel(zoom)
            for (c in atlas.countries) {
                if (c.rank > level) break
                if (!seen.contains(c.x, c.y)) continue
                val name = countryNames[c.code]?.uppercase(Locale.forLanguageTag(lang)) ?: continue
                centered(text("c${c.code}", name, styles.country, ems(styles.country, 11f)), cam.screen(c.x, c.y), colors.border, if (then) 0.85f else 1f)
            }
        }
        for (s in spots) if (!s.second) label(s)
        scaleBar(cam, colors, km) { text("km$it", it, styles.minor) }
        if (touring) traveller(player, cam.frame(), colors, walker, ship)
    }
}

/** The kinds of names on the map: lands in serif, places in sans, today's countries spaced out. */
private class AtlasStyles(ink: Color) {
    val power = TextStyle(fontSize = 15.sp, lineHeight = 18.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = ink)
    val smallPower = power.copy(fontSize = 12.5.sp, lineHeight = 15.sp)
    val people = power.copy(fontSize = 13.sp, lineHeight = 15.sp)
    val main = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ink)
    val minor = TextStyle(fontSize = 11.sp, color = ink)
    val selected = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = ink)
    val event = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = ink)
    val country = TextStyle(fontSize = 10.sp, lineHeight = 12.5.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, color = ink)
}

private fun DrawScope.diamond(at: Offset, r: Float, color: Color) {
    drawPath(Path().apply { moveTo(at.x, at.y - r); lineTo(at.x + r, at.y); lineTo(at.x, at.y + r); lineTo(at.x - r, at.y); close() }, color)
}

/** A round distance at the top left, under the buttons, true at the middle of the map. */
private fun DrawScope.scaleBar(cam: MapCamera, colors: MapColors, km: String, label: (String) -> TextLayoutResult) {
    if (cam.zoom < SCALE_BAR_FROM) return
    val perKm = cam.scale / Mercator.kmPerDegree(cam.y).toFloat()
    val room = 92.dp.toPx() / perKm
    val step = 10f.pow(kotlin.math.floor(kotlin.math.log10(room)))
    val length = listOf(5f, 2f, 1f).map { it * step }.first { it <= room }
    val w = length * perKm
    val x = 12.dp.toPx()
    val y = cam.above + 24.dp.toPx()
    val tick = 4.dp.toPx()
    val t = label(km.format(NumberFormat.getIntegerInstance().format(length.roundToInt())))
    for ((color, width) in listOf(colors.land to 4.dp.toPx(), colors.border to 1.5.dp.toPx())) {
        drawLine(color, Offset(x, y), Offset(x + w, y), width, StrokeCap.Round)
        drawLine(color, Offset(x, y - tick), Offset(x, y), width, StrokeCap.Round)
        drawLine(color, Offset(x + w, y - tick), Offset(x + w, y), width, StrokeCap.Round)
    }
    val at = Offset(x + 4.dp.toPx(), y - t.size.height - 2.dp.toPx())
    drawText(t, color = colors.land, topLeft = at, drawStyle = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
    drawText(t, color = colors.border, topLeft = at, drawStyle = Fill)
}

/** One finger moves the map, two zoom it. */
private fun Modifier.mapGestures(camera: MapCamera, scope: kotlinx.coroutines.CoroutineScope) = pointerInput(camera) {
    val slop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        camera.stop()
        val tracker = VelocityTracker()
        tracker.addPointerInputChange(down)
        var moving = false
        var multi = false
        var travel = Offset.Zero
        do {
            val event = awaitPointerEvent()
            if (event.changes.count { it.pressed } >= 2) multi = true
            val zoom = event.calculateZoom()
            val pan = event.calculatePan()
            if (!moving) {
                travel += pan
                if (travel.getDistance() > slop || (multi && zoom != 1f)) moving = true
            }
            if (moving) {
                // When the last finger lifts there is no centroid (it is NaN): zoom only
                // while two fingers are down and actually pinching.
                val centroid = event.calculateCentroid(useCurrent = true)
                camera.free = true
                if (zoom != 1f && centroid.isSpecified) camera.zoomBy(zoom, centroid)
                camera.panBy(pan)
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
            event.changes.firstOrNull { it.id == down.id }?.let { tracker.addPointerInputChange(it) }
        } while (event.changes.any { it.pressed })
        if (moving && !multi) tracker.calculateVelocity().let { camera.fling(scope, Offset(it.x, it.y)) }
    }
}

@Composable
internal fun MapCard(content: @Composable () -> Unit) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = Codex.leaf,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 6.dp,
    ) {
        // Inside the card: around it, it would cut off the card's shadow.
        Box(Modifier.animateContentSize()) { content() }
    }
}

/** The era's journeys in one line; [open], also what to notice on its map. */
@Composable
private fun EraCard(atlas: Atlas, map: AtlasMap, mode: MapMode, open: Boolean, onOpen: (Boolean) -> Unit, onRoute: (AtlasRoute) -> Unit) {
    MapCard {
        Column {
            if (open) {
                Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState()).padding(start = 18.dp, top = 12.dp, end = 18.dp)) {
                    Text(map.caption, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        stringResource(if (mode == MapMode.THEN) R.string.atlas_note else R.string.atlas_note_borders),
                        Modifier.padding(top = Codex.space.s),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (atlas.inEnglish || atlas.translation == "machine") {
                        Text(
                            stringResource(if (atlas.inEnglish) R.string.atlas_in_english else R.string.machine_translated),
                            Modifier.padding(top = Codex.space.xs),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val label = stringResource(if (open) R.string.atlas_less else R.string.atlas_more)
                val arrow = if (open) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp
                // With no journeys to show, there is room to say what the arrow does.
                if (map.routes.isEmpty()) {
                    Row(
                        Modifier.weight(1f).clickable { onOpen(!open) }.heightIn(min = 52.dp).padding(start = 18.dp, end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                        Icon(arrow, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    return@Row
                }
                Row(
                    Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(start = 10.dp, top = 6.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(Codex.space.s),
                ) {
                    for (r in map.routes) JourneyPill(r) { onRoute(r) }
                }
                IconButton(onClick = { onOpen(!open) }) { Icon(arrow, contentDescription = label, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}

/** What is at a place today, and in which country. */
internal fun AtlasPlace.todayIn(lang: String): String {
    val country = country?.let { Locale.Builder().setRegion(it).build().getDisplayCountry(Locale.forLanguageTag(lang)) }
    return listOfNotNull(today, country?.takeIf { it !in today }).joinToString(" · ")
}

/** A place: what happened there, where it is today and how far from Jerusalem. */
@Composable
private fun PlaceCard(p: AtlasPlace, atlas: Atlas, lang: String, onClose: () -> Unit, onOpenVerse: (Int) -> Unit) {
    val away = atlas.places[JERUSALEM]?.takeIf { it != p }?.let { j ->
        val d = Mercator.distanceKm(p.lat, p.lon, j.lat, j.lon)
        // Near ones to the kilometre, far ones only roughly.
        val step = if (d < 20) 1 else if (d < 200) 5 else 10
        stringResource(R.string.atlas_distance, NumberFormat.getIntegerInstance(Locale.forLanguageTag(lang)).format((d / step).roundToInt() * step))
    }
    MapCard {
        Column(Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 12.dp)) {
            CardTitle(p.name, away, onClose)
            Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()).padding(end = 12.dp)) {
                p.note?.let { Text(it, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium) }
                Text(
                    stringResource(R.string.atlas_today, p.todayIn(lang)),
                    Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                RefChips(p.refs, onOpenVerse)
            }
        }
    }
}

@Composable
private fun TextCard(title: String, label: String, text: String, onClose: () -> Unit) {
    MapCard {
        Column(Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 12.dp)) {
            CardTitle(title, label, onClose)
            Text(text, Modifier.padding(top = 4.dp, end = 12.dp), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun CardTitle(title: String, label: String?, onClose: () -> Unit, labelLines: Int = Int.MAX_VALUE) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(top = 6.dp)) {
            label?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = Codex.colors.rubric, maxLines = labelLines, overflow = TextOverflow.Ellipsis) }
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        }
        IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.family_close)) }
    }
}

/** What the colours, lines and marks mean, and how far to trust them. */
@Composable
private fun Legend(onDismiss: () -> Unit) {
    val colors = mapColors()
    val scheme = MaterialTheme.colorScheme
    val event = Codex.colors.hebrew
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.family_close)) } },
        title = { Text(stringResource(R.string.atlas_legend)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LegendRow(stringResource(R.string.atlas_legend_power)) {
                    drawRect(colors.tone("egypt"), alpha = 0.35f)
                    drawRect(colors.tone("egypt"), style = Stroke(1.6.dp.toPx()))
                }
                LegendRow(stringResource(R.string.atlas_legend_border)) {
                    drawLine(colors.border, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.2.dp.toPx())
                }
                LegendRow(stringResource(R.string.atlas_legend_place)) { drawCircle(scheme.onSurface, 4.dp.toPx()) }
                LegendRow(stringResource(R.string.atlas_legend_route)) {
                    drawLine(colors.routes[0], Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 2.6.dp.toPx(), StrokeCap.Round)
                }
                LegendRow(stringResource(R.string.atlas_legend_sea)) {
                    drawLine(
                        colors.routes[0], Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 2.6.dp.toPx(), StrokeCap.Round,
                        PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 6.4.dp.toPx())),
                    )
                }
                LegendRow(stringResource(R.string.atlas_elsewhere)) { diamond(center, 5.dp.toPx(), event) }
                Text(stringResource(R.string.atlas_note_borders), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.atlas_source), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        },
    )
}

@Composable
private fun LegendRow(label: String, mark: DrawScope.() -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Canvas(Modifier.size(28.dp, 14.dp), mark)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
