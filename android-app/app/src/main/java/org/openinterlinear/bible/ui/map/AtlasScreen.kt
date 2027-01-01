package org.openinterlinear.bible.ui.map

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.ui.text.font.FontStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext
import kotlin.math.cos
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.semantics.Role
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
import android.app.Activity
import org.openinterlinear.bible.data.AtlasPower
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.activity.compose.BackHandler
import android.app.ActivityManager
import androidx.compose.animation.animateColorAsState
import androidx.core.view.WindowCompat
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.OwnTexts
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Atlas
import org.openinterlinear.bible.data.AtlasLandmark
import org.openinterlinear.bible.data.AtlasMap
import org.openinterlinear.bible.data.AtlasPlace
import org.openinterlinear.bible.data.AtlasRoute
import org.openinterlinear.bible.data.MapBox
import org.openinterlinear.bible.data.MapFrame
import org.openinterlinear.bible.data.MapLand
import org.openinterlinear.bible.data.MapWorld
import org.openinterlinear.bible.data.Mercator
import org.openinterlinear.bible.data.PlacePhoto
import org.openinterlinear.bible.data.RecordPin
import org.openinterlinear.bible.data.RecordTopic
import org.openinterlinear.bible.data.Records
import org.openinterlinear.bible.ui.eraLook
import org.openinterlinear.bible.ui.family.treeColors
import org.openinterlinear.bible.ui.guide.RefChips
import org.openinterlinear.bible.ui.objects.AssetPicture
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.EmblemTile
import org.openinterlinear.bible.ui.theme.FloatingCard
import org.openinterlinear.bible.ui.theme.FloatingRound
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.SegmentedToggle
import org.openinterlinear.bible.ui.theme.footEdges
import org.openinterlinear.bible.ui.theme.safeEdges
import org.openinterlinear.bible.ui.theme.steerable
import org.openinterlinear.bible.ui.theme.wantsStillness
import org.openinterlinear.bible.ui.theme.zoomByWheel
import org.openinterlinear.bible.ui.uiLanguage

/** Which world to draw: that of the Bible, today's, or today's borders over the Bible's. */
enum class MapMode { THEN, BOTH, NOW }

private const val JERUSALEM = "jerusalem"

/** Pins nearer to each other than this are drawn as one; one that is chosen has this much room around it (dp). */
private val PIN_APART = 26.dp
private const val PIN_ROOM = 56f

/** A map less high than this is on a phone held sideways. */
private val LOW = 480.dp

/** A place that is chosen is seen from at least this near (dp per degree). */
private const val PLACE_ZOOM = 30f
/** A landmark from nearer, and in Jerusalem, where they lie close together, from very near. */
private const val LANDMARK_ZOOM = 90f
private const val CITY_ZOOM = 3600f

/** Over whole continents no one length is right, so there is no scale bar below this zoom. */
private const val SCALE_BAR_FROM = 3f

/** The main places are marked from this zoom, and the smaller ones from the next. */
private const val MAIN_FROM = 4f
private const val MINOR_FROM = 11f
/** What people of the Bible named, and other landmarks, from this zoom; on a journey only from closer in. */
private const val LANDMARKS_FROM = 24f
private const val LANDMARKS_BY_THE_WAY = 90f
/** Today's borders are not known to the street: they fade out between these. */
private const val BORDERS_TO = 400f
private const val BORDERS_GONE = 1200f
/** The colours of the kingdoms grow thinner between these, */
private const val TINT_TO = 250f
private const val TINT_THIN = 1000f
/** and from here on Jerusalem has its walls. */
private const val TOWN_FROM = 900f
private const val CITY_FROM = 2400f
/** On the whole globe only the journey one is on is drawn; the others from this zoom. */
private const val ROUTES_FROM = 4f
/** The old roads are drawn from this zoom, and named somewhat closer in. */
private const val ROADS_FROM = 12f

/** How well a place has to be seen on the globe for its name: not at the very edge, where names would crowd. */
private const val WELL = 1f

/** How far something has come in that shows from this zoom: 0 to 1. */
private fun fade(zoom: Float, from: Float) = ((zoom / from - 1) / 0.18f).coerceIn(0f, 1f)

/** Natural Earth ranks the countries' names by the zoom of a web map, 256 dp wide for the whole world. */
private fun countryLevel(zoom: Float) = log2(zoom * 360 / 256) + if (zoom < 5f) 0.9f else 1.6f

/** Whether anything with a name can be seen, or the reader is out in an empty part of the world. */
private fun Atlas.hasNamesIn(part: MapBox, zoom: Float, map: AtlasMap, mode: MapMode): Boolean {
    if (map.spots.any { zoom > (if (it.main) MAIN_FROM else MINOR_FROM) && part.contains(it.place.x, it.place.y) }) return true
    if (zoom > LANDMARKS_FROM && map.closer.any { part.contains(it.place.x, it.place.y) }) return true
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
 * to show (from a book's own map), [route] a journey to set out on. [topic] pins what is recorded
 * of places on it, such as the miracles of Jesus, and [record] is one of them to show. The map has
 * the whole screen; its buttons and cards float over it.
 */
@Composable
fun AtlasScreen(
    container: AppContainer, era: String?, place: String?, route: String?, topic: String?, record: String?,
    onBack: () -> Unit, onOpenVerse: (Int) -> Unit, onPlace: (String) -> Unit, onRecord: (String) -> Unit,
) {
    val lang = uiLanguage()
    val atlas by produceState<Atlas?>(null, lang) { value = container.repository.atlas(lang) }
    val world by produceState<MapWorld?>(null) { value = container.repository.mapWorld() }
    val land by produceState<MapLand?>(null, lang) { value = container.land.land(lang) }
    val photos by produceState(emptyMap<String, PlacePhoto>()) { value = container.objects.places() }
    var eraKey by rememberSaveable { mutableStateOf(era) }
    var mode by rememberSaveable { mutableStateOf(MapMode.BOTH) }
    var topicKey by rememberSaveable { mutableStateOf(topic) }
    val records by produceState<Records?>(null, lang, topicKey) { if (topicKey != null) value = container.objects.records(lang) }
    // "place:…", "route:…", "event:…", "power:…" or "pin:…"
    var selected by rememberSaveable { mutableStateOf(place?.let { "place:$it" } ?: route?.let { "route:$it" } ?: record?.let { "pin:$it" }) }
    var legend by rememberSaveable { mutableStateOf(false) }
    var eras by rememberSaveable { mutableStateOf(false) }
    var layers by rememberSaveable { mutableStateOf(false) }
    var searching by rememberSaveable { mutableStateOf(false) }
    // Where the map was before it flew to what was chosen, to go back there.
    var before by remember { mutableStateOf<FloatArray?>(null) }
    // What was looked for by its name is where one wants to be: closing its card leaves the map there.
    var staying by remember { mutableStateOf(false) }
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
        val l = land
        val theme = topicKey?.let { records?.topic(it) }
        if (a == null || w == null || l == null || (topicKey != null && records == null)) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
            return@Box
        }
        SideEffect { camera.relief = l.relief; camera.leans = settings.mapHills }
        val pin = selected?.removePrefixOrNull("pin:")?.let { key -> theme?.pins?.firstOrNull { p -> p.records.any { it.key == key } } }
        // What is pinned is seen in the world of its own time.
        val map = (pin?.records?.first()?.era ?: eraKey ?: theme?.records?.first()?.era).let { era -> a.maps.firstOrNull { it.era.key == era } } ?: a.maps.first { it.era.key == "jesus" }
        val spot = selected?.removePrefixOrNull("place:")?.let { a.places[it] }
        val journey = selected?.removePrefixOrNull("route:")?.let { key -> map.routes.firstOrNull { it.key == key } }
        val event = selected?.removePrefixOrNull("event:")?.let { key -> map.elsewhere.firstOrNull { it.key == key } }
        val power = selected?.removePrefixOrNull("power:")?.let { name -> map.powers.firstOrNull { it.name == name } }
        /** Closes the card and, unless the reader has moved the map since, goes back to where it was. */
        val close = {
            selected = null
            before?.takeIf { !camera.free }?.let { camera.back(scope, it) }
            before = null
        }
        BackHandler(enabled = selected != null || layers) { if (layers) layers = false else close() }
        val player = journey?.let { r -> rememberSaveable(r, saver = JourneyPlayer.saver(r, camera)) { JourneyPlayer(r, camera) } }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            // On a phone held sideways the card stands beside the map's middle, not over it.
            val low = maxHeight < LOW
            AtlasCanvas(a, map, w, l, camera, mode, settings.mapHills, selected, player, lang, theme, pin, onLean = { hills -> container.settings.update { it.copy(mapHills = hills) } }, onSelect = { key ->
                val stop = key?.removePrefixOrNull("step:")?.toInt()
                // Several pins that lie on each other from here: closer in they come apart.
                val several = key?.removePrefixOrNull("pins:")?.split(',')?.let { keys -> theme?.pins?.filter { it.key in keys } }
                // The first tap beside the open layers only closes them; a stray one on the map does not end a journey.
                if (key == null && layers) layers = false
                else if (several != null) { camera.free = true; camera.flyTo(scope, RecordTopic.around(several)) }
                else if (stop != null) player?.goTo(scope, stop) else if (key != null) selected = key else if (player == null) close()
            })
            // The clock stays readable over the map.
            val dark by remember { derivedStateOf { camera.sight.sky && camera.sight.map(Offset(camera.view.width / 2f, 0f)) == null } }
            StatusBarOver(dark)
            val haze by animateColorAsState(if (dark) MapSky.SPACE else mapColors().land, label = "haze")
            Box(
                Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars.add(WindowInsets(top = 20.dp)))
                    .background(Brush.verticalGradient(0f to haze.copy(alpha = 0.85f), 0.5f to haze.copy(alpha = 0.6f), 1f to haze.copy(alpha = 0f))),
            )

            val lost by remember(a, map, mode) { derivedStateOf {
                // On the globe one is lost only when the Bible's lands are round the back.
                camera.view.width > 0 && if (camera.sight.sky) a.places[JERUSALEM]?.let { camera.sight.front(it.x, it.y) < 0.4f } == true
                else !a.hasNamesIn(camera.open, camera.zoom, map, mode)
            } }
            val astray by remember(player) { derivedStateOf { player != null && player.started && camera.free && !camera.open.contains(player.x, player.y) } }
            val middle = Modifier.align(Alignment.Center).padding(horizontal = 64.dp).offset { IntOffset(0, (camera.above - camera.covered) / 2) }
            val home = a.places[JERUSALEM]
            if (player?.started == true) {
                if (astray) WayBack(journey.steps[player.step].name, player.x, player.y, camera, middle) { player.find(scope) }
            } else if (home != null && lost) {
                WayBack(home.name, home.x, home.y, camera, middle) { camera.flyTo(scope, theme?.box ?: map.home) }
            }
            fun move(to: MapCamera.() -> Unit) { camera.free = true; camera.to() }

            // The card's height, or beside a journey on a sideways phone its width.
            fun cover(card: IntSize) = camera.cover(if (low) 0 else card.height, if (low && player != null) card.width else 0)
            var card by remember { mutableStateOf(IntSize.Zero) }
            LaunchedEffect(low, player != null) { cover(card) }
            val maxText = maxHeight * if (low) 0.42f else 0.28f
            Column(
                Modifier.align(Alignment.BottomEnd).offset { IntOffset(0, if (low) 0 else -camera.covered) }
                    .windowInsetsPadding(footEdges(above = !low)).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(Codex.space.s),
            ) {
                FloatingRound(painterResource(R.drawable.ic_hills), stringResource(R.string.atlas_hills), selected = settings.mapHills) {
                    container.settings.update { it.copy(mapHills = !it.mapHills) }
                }
                FloatingRound(rememberVectorPainter(Icons.Default.Add), stringResource(R.string.family_zoom_in)) { move { zoomTo(scope, 2f) } }
                FloatingRound(painterResource(R.drawable.ic_remove), stringResource(R.string.family_zoom_out)) { move { zoomTo(scope, 0.5f) } }
            }
            Box(
                Modifier.align(if (low) Alignment.BottomStart else Alignment.BottomCenter)
                    .padding(top = with(LocalDensity.current) { camera.above.toDp() })
                    .onSizeChanged { card = it; cover(it) }
                    .windowInsetsPadding(footEdges())
                    .widthIn(max = if (low) 340.dp else 560.dp).fillMaxWidth().padding(10.dp),
            ) {
                when {
                    spot != null -> PlaceCard(spot, a, l.heights[spot.key], photos[spot.key], lang, close, onOpenVerse) { onPlace(spot.key) }
                    player != null -> JourneyCard(
                        player, l.journeys[journey.key], lang, scope, maxText, settings.journeyStory,
                        { shown -> container.settings.update { it.copy(journeyStory = shown) } }, onOpenVerse,
                    )
                    power != null -> PowerCard(power, map, lang, close) { selected = "place:$it" }
                    pin != null -> PinCard(pin, lang, close, onOpenVerse, onRecord)
                    event != null -> TextCard(event.name, stringResource(R.string.atlas_elsewhere), event.note, close)
                    theme != null -> TopicCard(theme) { p -> eraKey = p.records.first().era; selected = "pin:${p.key}" }
                    else -> EraCard(a, map, mode, open, { open = it }) { r ->
                        selected = "route:${r.key}"
                        starting = r.key
                    }
                }
            }

            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                Row(
                    Modifier.fillMaxWidth().onSizeChanged { camera.cover(top = it.height) }
                        .windowInsetsPadding(safeEdges().only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Codex.space.s),
                ) {
                    FloatingRound(rememberVectorPainter(Icons.AutoMirrored.Filled.ArrowBack), stringResource(R.string.action_back), onClick = onBack)
                    Box(Modifier.weight(1f)) {
                        MapTitle(map, journey?.name ?: theme?.let { RecordKind.of(it.key) }?.let { stringResource(it.title) }, onClick = { layers = false; eras = true }, onEnd = {
                            // The map stays in the time it shows.
                            if (journey == null) { eraKey = map.era.key; topicKey = null }
                            close()
                        })
                    }
                    FloatingRound(painterResource(R.drawable.ic_layers), stringResource(R.string.atlas_legend), selected = layers) { layers = !layers }
                }
                if (!layers) Box(Modifier.windowInsetsPadding(safeEdges().only(WindowInsetsSides.Horizontal)).padding(end = 10.dp, top = 2.dp)) {
                    FloatingRound(rememberVectorPainter(Icons.Default.Search), stringResource(R.string.atlas_search)) { searching = true }
                }
                if (camera.bearing != 0f && !layers) Compass(camera.bearing, Modifier.windowInsetsPadding(safeEdges().only(WindowInsetsSides.Horizontal)).padding(end = 10.dp, top = 8.dp)) { camera.northUp(scope) }
                if (layers) LayersCard(
                    mode, { mode = it },
                    onWorld = { layers = false; move { wholeEarth(scope) } },
                    onHome = { layers = false; move { flyTo(scope, theme?.box ?: map.home) } },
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
                if (journey != null || event != null || pin != null || (spot != null && m.spots.none { it.place == spot } && m.landmarks.none { it.place == spot })) selected = null
                if (!stay) camera.flyTo(scope, m.home)
            }
        }
        if (searching) MapSearch(a, map, onDismiss = { searching = false }) { era, key ->
            searching = false
            if (era != map.era.key) eraKey = era
            staying = selected != key
            selected = key
            starting = key.removePrefixOrNull("route:")
        }
        /** So near that the pins around it stand clear of it. */
        fun nearFor(p: RecordPin) = theme?.pins.orEmpty().filter { it != p }.minOfOrNull { hypot(it.x - p.x, it.y - p.y) }.let { (PIN_ROOM / (it ?: 1f)).coerceIn(PLACE_ZOOM, CITY_ZOOM) }
        fun nearFor(p: AtlasPlace) = when {
            map.closer.none { it.place == p } -> PLACE_ZOOM
            l.relief.detail(p.x, p.y) > 0.5f -> CITY_ZOOM
            else -> LANDMARK_ZOOM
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
                spot != null -> { camera.show(map.home); camera.focus(scope, spot.x, spot.y, nearFor(spot)) }
                pin != null -> { camera.show(theme!!.box); camera.focus(scope, pin.x, pin.y, nearFor(pin)) }
                else -> camera.show(theme?.box ?: map.home)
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
        // The map flies to what was chosen, and so near that it can be seen what is around it.
        LaunchedEffect(selected) {
            if (!camera.placed || (spot == null && event == null && power == null && pin == null)) return@LaunchedEffect
            if (staying) before = null else if (before == null || camera.free) before = camera.here()
            staying = false
            camera.free = false
            if (spot != null) camera.focus(scope, spot.x, spot.y, nearFor(spot))
            if (event != null) camera.focus(scope, event.x, event.y, 0f)
            if (pin != null) { eraKey = map.era.key; camera.focus(scope, pin.x, pin.y, nearFor(pin)) }
            if (power != null) camera.flyTo(scope, power.box)
        }
        LaunchedEffect(selected, camera.covered) {
            if (!camera.placed) return@LaunchedEffect
            // An opened card may cover the traveller; once it has its size, the map makes way.
            if (player != null && player.started && !camera.free) {
                delay(200)
                player.find(scope)
            }
        }
    }
    if (legend) Legend(onDismiss = { legend = false })
}

/** Keeps the clock readable: light over the dark of space, otherwise as the rest of the app has it. */
@Composable
private fun StatusBarOver(dark: Boolean) {
    val view = LocalView.current
    val night = mapColors().dark
    val window = (LocalContext.current as? Activity)?.window ?: return
    DisposableEffect(dark, night) {
        val bars = WindowCompat.getInsetsController(window, view)
        bars.isAppearanceLightStatusBars = !dark && !night
        bars.isAppearanceLightNavigationBars = !dark && !night
        onDispose { bars.isAppearanceLightStatusBars = !night; bars.isAppearanceLightNavigationBars = !night }
    }
}

private fun String.removePrefixOrNull(prefix: String) = if (startsWith(prefix)) removePrefix(prefix) else null

/** Which map this is: its era and moment, or the [subject], a journey or what is pinned on it, and its era. A tap opens the list of eras. */
@Composable
private fun MapTitle(map: AtlasMap, subject: String?, onClick: () -> Unit, onEnd: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = Codex.pill, color = colors.surfaceContainerLow, contentColor = colors.onSurface, shadowElevation = 4.dp) {
        Row(Modifier.heightIn(min = 46.dp).padding(start = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            if (LocalDensity.current.fontScale < LARGE_TEXT) EmblemTile(eraLook(map.era.key), size = 34.dp)
            Column(Modifier.weight(1f, fill = false).padding(start = 8.dp, top = 4.dp, bottom = 4.dp)) {
                Text(subject ?: map.era.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (subject != null) map.era.name else map.moment, style = MaterialTheme.typography.labelSmall, color = Codex.colors.rubric,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (subject == null) Icon(Icons.Default.ArrowDropDown, contentDescription = null, Modifier.padding(start = 2.dp, end = 10.dp), tint = colors.onSurfaceVariant)
            else IconButton(onClick = onEnd, Modifier.size(44.dp)) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.family_close), Modifier.size(20.dp))
            }
        }
    }
}

/** Which way north is, on a map that has been turned; a tap puts it at the top again. */
@Composable
private fun Compass(bearing: Float, modifier: Modifier, onClick: () -> Unit) {
    val label = stringResource(R.string.atlas_north)
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, modifier.size(46.dp).semantics { contentDescription = label }, shape = CircleShape, color = colors.surfaceContainerLow, shadowElevation = 4.dp) {
        val north = Codex.colors.rubric
        val south = colors.onSurfaceVariant
        Canvas(Modifier.padding(9.dp).rotate(-bearing)) {
            val w = size.width * 0.17f
            val c = center
            drawPath(Path().apply { moveTo(c.x, 0f); lineTo(c.x + w, c.y); lineTo(c.x - w, c.y); close() }, north)
            drawPath(Path().apply { moveTo(c.x, size.height); lineTo(c.x + w, c.y); lineTo(c.x - w, c.y); close() }, south, 0.55f)
        }
    }
}

/** What is drawn on the map, and two ways to see more of it. */
@Composable
private fun LayersCard(mode: MapMode, onMode: (MapMode) -> Unit, onWorld: () -> Unit, onHome: () -> Unit, onLegend: () -> Unit) {
    // Under its button; where the screen is wide, no wider than it needs to be.
    Box(Modifier.windowInsetsPadding(safeEdges().only(WindowInsetsSides.Horizontal)).padding(horizontal = 10.dp).widthIn(max = 400.dp)) {
        FloatingCard {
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
            Icon(painterResource(R.drawable.ic_toward), contentDescription = null, Modifier.size(20.dp).rotate(turn - camera.bearing), tint = Codex.colors.rubric)
            Text(
                name + " · " + stringResource(R.string.atlas_km, NumberFormat.getIntegerInstance().format((km / 10).roundToInt() * 10)),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

/** What may be under a finger: its key and where it was drawn. */
private class Hit(val key: String, val at: Offset, var label: Rect? = null)

/** A place that has been marked, to be named if there is room; a [landmark] in its own way, a mountain with its height. */
private class Marked(val place: AtlasPlace, val main: Boolean, val hit: Hit, val landmark: AtlasLandmark? = null, val metres: Int? = null)

@Composable
private fun AtlasCanvas(
    atlas: Atlas, map: AtlasMap, world: MapWorld, land: MapLand, camera: MapCamera, mode: MapMode, hills: Boolean, selected: String?, player: JourneyPlayer?, lang: String,
    theme: RecordTopic?, pin: RecordPin?,
    onLean: (Boolean) -> Unit, onSelect: (String?) -> Unit,
) {
    val colors = mapColors()
    val branches = treeColors()
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val painter = remember { MapPainter() }
    val screenDensity = LocalDensity.current.density
    val context = LocalContext.current
    val thrifty = remember { context.getSystemService(ActivityManager::class.java).let { it.isLowRamDevice || it.memoryClass < 192 } }
    val tiles = remember(land) { MapTiles(screenDensity, land.relief, thrifty) }
    val sky = remember { MapSky() }
    val shading by produceState<Shading?>(null, land, colors.dark) { value = withContext(Dispatchers.Default) { Shading(land.relief, colors.dark) } }
    // Lands, hills, seas and borders are drawn as tiles; the journeys come over them.
    val shown = remember(map, mode, colors.dark, shading) { Any() }
    LaunchedEffect(tiles, shown) {
        val s = shading ?: return@LaunchedEffect
        tiles.make { f, painter ->
            drawRect(colors.land)
            s.draw(this, f)
            // Close in, the land itself is what there is to see.
            val tint = 1 - 0.65f * ((f.scale / density - TINT_TO) / (TINT_THIN - TINT_TO)).coerceIn(0f, 1f)
            if (mode != MapMode.NOW) for (p in map.powers) if (p.box.overlaps(f.visible)) painter.power(this, p.rings, f, colors.tone(p.tone), colors.dark, tint)
            painter.water(this, world, f, colors)
            val clear = ((BORDERS_GONE - f.scale / density) / (BORDERS_GONE - BORDERS_TO)).coerceIn(0f, 1f)
            if (mode != MapMode.THEN && clear > 0f) painter.lines(this, world.borders, f, colors.border, if (f.scale / density < 6f) 0.6f else 0.9f, clear * if (mode == MapMode.BOTH) 0.6f else 0.85f)
        }
    }
    // It leans back or lies down when it is told to; by hand it can lean in between.
    val still = context.wantsStillness()
    LaunchedEffect(hills) {
        val to = if (hills) 1f else 0f
        if ((camera.lean > 0f) == hills) return@LaunchedEffect
        if (still) camera.lean = to else animate(camera.lean, to, animationSpec = tween(900, easing = FastOutSlowInEasing)) { v, _ -> camera.lean = v }
    }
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
    val metres = stringResource(R.string.atlas_metres)
    val higher = stringResource(R.string.atlas_times_higher)
    val number = remember(lang) { NumberFormat.getIntegerInstance(OwnTexts.numbers(lang)) }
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
    val pinColor = (theme?.let { RecordKind.of(it.key) } ?: RecordKind.LAND).look.color.let { if (colors.dark) lerp(it, Color.White, 0.18f) else it }
    val pinInk = if (colors.dark) lerp(pinColor, Color.White, 0.45f) else pinColor
    val chosen = selected?.removePrefixOrNull("power:")?.let { name -> map.powers.firstOrNull { it.name == name } }

    Canvas(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .background(colors.sea)
            .onSizeChanged { camera.view = it; if (camera.placed) camera.clamp() }
            .semantics { contentDescription = description }
            .steerable()
            .zoomByWheel(camera) { by, at -> camera.stop(); camera.free = true; camera.zoomBy(by, at) }
            .mapGestures(camera, scope, leaned = { onLean(camera.lean > 0.05f) }) { tap ->
                val hit = hits.lastOrNull { it.label?.contains(tap) == true }
                    ?: hits.minByOrNull { (it.at - tap).getDistance() }?.takeIf { (it.at - tap).getDistance() < 28 * screenDensity }
                select(hit?.key)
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
        val sight = cam.sight
        val pins = if (player == null) theme?.pins.orEmpty() else emptyList()
        // Under pins the ways of the journeys would only be in the way.
        val routes = (if (pins.isEmpty()) map.routes else emptyList()).filter { !it.hidden || it.key == selectedRoute }.sortedBy { it.key == selectedRoute }
        fun strength(own: Boolean) = if (selectedRoute == null || (own && !touring)) 1f else if (own) 0.5f else 0.2f
        val roads = if (then && zoom > ROADS_FROM) land.roads.filter { it.isOf(map.era.key) } else emptyList()
        sky.behind(this, sight, colors)
        tiles.draw(this, sight, shown, cam.bearing * MapSight.RAD, cam.ahead)
        sky.over(this, sight, colors)
        // The land that is chosen stands out from the rest.
        chosen?.let { p ->
            val land = Path().apply { fillType = PathFillType.EvenOdd; for (ring in p.rings) addPath(sight.around(ring)) }
            val rest = Path().apply { addRect(Rect(Offset.Zero, size)); op(this, land, PathOperation.Difference) }
            drawPath(rest, MapSky.SPACE, if (colors.dark) 0.5f else 0.3f)
            drawPath(land, colors.tone(p.tone), style = Stroke(2.6.dp.toPx(), join = StrokeJoin.Round))
        }
        if (zoom > TOWN_FROM) for (t in land.town) if (sight.mayShow(t.ring.box) && (now || !t.walls)) {
            val ring = sight.around(t.ring)
            val shown = fade(zoom, TOWN_FROM)
            if (!t.walls) drawPath(ring, colors.road, 0.22f * shown)
            drawPath(ring, colors.land, 0.8f * shown, Stroke(4.4.dp.toPx(), join = StrokeJoin.Round))
            drawPath(ring, colors.road, shown, Stroke((if (t.walls) 2.2f else 1.6f).dp.toPx(), join = StrokeJoin.Round))
        }
        for (r in roads) road(r, sight, cam.scale, colors)
        for (r in routes) {
            val own = r.key == selectedRoute
            if (own || then) route(r, sight, cam.scale, colors, strength(own) * if (own) 1f else fade(zoom, ROUTES_FROM))
        }
        if (touring) travelled(player, sight, cam.scale, colors)
        // The far land fades into the sky.
        val haze = (cam.above + 70.dp.toPx()) * (1 - sight.c) / (1 - cos(0.84f)) * (1 - sight.round)
        if (haze > 1f) drawRect(Brush.verticalGradient(0f to colors.sky, 0.45f to colors.sky.copy(alpha = 0.75f), 1f to colors.sky.copy(alpha = 0f), endY = haze), size = Size(size.width, haze))

        // Marks and names, the most important first; one that would cover another is left out.
        val low = size.height < LOW.toPx()
        val top = cam.above.toFloat()
        val foot = size.height - cam.covered
        val header = Rect(0f, 0f, size.width, top)
        val buttons = Rect(size.width - 62.dp.toPx(), foot - (if (low) 182 else 168).dp.toPx(), size.width, foot)
        val scaleBar = Rect(0f, top, 112.dp.toPx(), top + (if (sight.hilly) 48 else 32).dp.toPx())
        space.reset(size.width, foot, header, buttons, if (zoom < SCALE_BAR_FROM) Rect.Zero else scaleBar)
        hits.clear()
        val spots = ArrayList<Marked>()
        val r = 3.4.dp.toPx()
        fun mark(at: Offset, half: Float) = Rect(at.x - half, at.y - half, at.x + half, at.y + half)
        /** Where a map point is on the screen, or null if it is outside it or round the back of the globe. */
        fun where(mx: Float, my: Float, edge: Float = 0.25f): Offset? =
            if (sight.round > 0f && sight.front(mx, my) < edge) null else cam.screen(mx, my).takeIf { it.x >= 0 && it.y >= 0 && it.x <= size.width && it.y <= size.height }
        fun spot(p: AtlasPlace, main: Boolean, must: Boolean) {
            // In the city itself are its walls and what stood within them.
            if (zoom > CITY_FROM && p.key == JERUSALEM && !must) return
            val at = where(p.x, p.y) ?: return
            val size = if (must) r * 1.7f else if (main) r * 1.15f else r * 0.85f
            // Places on top of each other from this far away are shown when zoomed in.
            if (!space.claim(mark(at, size + (if (main) 0f else 2.dp.toPx()))) && !must) return
            val shown = if (must) 1f else fade(zoom, if (main) MAIN_FROM else MINOR_FROM)
            drawCircle(colors.land, size + 1.6.dp.toPx(), at, shown)
            drawCircle(if (must) scheme.primary else scheme.onSurface, size, at, shown)
            if (must) drawCircle(scheme.primary, size + 5.dp.toPx(), at, style = Stroke(2.dp.toPx()))
            val hit = Hit("place:${p.key}", at)
            hits += hit
            spots += Marked(p, main, hit)
        }
        /** A mountain stands on its spot, water is a drop, anything else a standing stone. */
        fun landmark(l: AtlasLandmark) {
            val at = where(l.place.x, l.place.y) ?: return
            if (!space.claim(mark(at, 5.5.dp.toPx()))) return
            val metres = if (l.kind == AtlasLandmark.Kind.MOUNTAIN) land.peakAt(l.place)?.metres else null
            when (l.kind) {
                AtlasLandmark.Kind.MOUNTAIN -> peak(at, colors.ink(colors.road), colors.land)
                AtlasLandmark.Kind.WATER -> drop(at, colors.ink(colors.river), colors.land)
                AtlasLandmark.Kind.OTHER -> stone(at, eventColor, colors.land)
            }
            val hit = Hit("place:${l.place.key}", at)
            hits += hit
            spots += Marked(l.place, false, hit, l, metres)
        }
        // The stops of a journey: first where the traveller is or is going, then where it begins and ends.
        val stops = ArrayList<Pair<JourneyMark, Hit>>()
        fun here(m: JourneyMark) = player?.step in m.steps
        if (player != null) for (m in player.marks.sortedByDescending { if (here(it)) 2 else if (0 in it.steps || player.route.steps.lastIndex in it.steps) 1 else 0 }) {
            val at = where(m.x, m.y) ?: continue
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
        // The pins: of those that would stand on each other, one with the number of all.
        val groups = ArrayList<Pair<Offset, ArrayList<RecordPin>>>()
        for (p in pins.sortedByDescending { if (it == pin) Int.MAX_VALUE else it.count }) {
            val at = where(p.x, p.y) ?: continue
            val near = groups.firstOrNull { (it.first - at).getDistance() < PIN_APART.toPx() }
            if (near != null) near.second += p else groups += at to arrayListOf(p)
        }
        val pinned = groups.map { (at, own) ->
            val on = pin in own
            val head = pinAt(at, on)
            // Even where it touches another pin, no name may cover it.
            space.take(Rect(head.x - 11.dp.toPx(), head.y - 11.dp.toPx(), head.x + 11.dp.toPx(), at.y))
            val hit = Hit(if (own.size == 1 || on) "pin:${own[0].key}" else own.joinToString(",", "pins:") { it.key }, head)
            hits += hit
            Triple(at, own, hit)
        }
        val passed = player?.places.orEmpty() + pins.mapNotNull { it.records.first().place?.key }
        atlas.places[selectedPlace]?.let { spot(it, main = true, must = true) }
        if (zoom > MAIN_FROM) for (s in map.spots) if (s.main && s.place.key != selectedPlace && s.place.key !in passed) spot(s.place, main = true, must = false)
        if (zoom > MINOR_FROM) for (s in map.spots) if (!s.main && s.place.key != selectedPlace && s.place.key !in passed) spot(s.place, main = false, must = false)

        val landmarks = if (then && pins.isEmpty() && zoom > (if (player == null) LANDMARKS_FROM else LANDMARKS_BY_THE_WAY)) map.closer.filter { it.place.key != selectedPlace && it.place.key !in passed } else emptyList()
        for (l in landmarks) landmark(l)

        /** A name at its place on the map, over a soft edge in the land's colour. */
        fun DrawScope.name(t: TextLayoutResult, at: Offset, color: Color) {
            drawText(t, color = halo.copy(alpha = halo.alpha * color.alpha), topLeft = at, drawStyle = Stroke(3.2.dp.toPx(), join = StrokeJoin.Round))
            // The outline style would otherwise stay on for the name itself.
            drawText(t, color = color, topLeft = at, drawStyle = Fill)
        }
        fun centered(t: TextLayoutResult, at: Offset, color: Color, alpha: Float = 1f, key: String? = null): Boolean {
            val top = Offset(at.x - t.size.width / 2f, at.y - t.size.height / 2f)
            val box = Rect(top, Size(t.size.width.toFloat(), t.size.height.toFloat()))
            if (!space.fits(box)) return false
            space.take(box)
            name(t, top, color.copy(alpha = alpha))
            // A name can be tapped on its letters only: around it are the places of the land.
            if (key != null) hits.add(0, Hit(key, Offset(-1e6f, -1e6f), box))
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
        fun label(s: Marked) {
            val p = s.place
            val main = s.main
            val hit = s.hit
            if (s.landmark != null) {
                val high = s.metres?.let { "\n" + metres.format(number.format(it)) }.orEmpty()
                val color = when (s.landmark.kind) {
                    AtlasLandmark.Kind.MOUNTAIN -> colors.ink(colors.road)
                    AtlasLandmark.Kind.WATER -> colors.ink(colors.river)
                    AtlasLandmark.Kind.OTHER -> eventColor
                }
                hit.label = beside(text("m${p.key}", p.name + high, styles.landmark, ems(styles.landmark, 11f)), hit.at, color, must = false)
                return
            }
            val must = p.key == selectedPlace
            val t = text("p$then$main$must${p.key}", nameOf(p), if (must) styles.selected else if (main) styles.main else styles.minor)
            hit.label = beside(t, hit.at, if (must) scheme.primary else scheme.onSurface.copy(alpha = fade(zoom, if (main) MAIN_FROM else MINOR_FROM)), must)
        }
        spots.firstOrNull { it.place.key == selectedPlace }?.let { label(it) }
        for ((at, own, hit) in pinned) {
            val on = pin in own
            val first = if (on) pin!! else own[0]
            val t = text("q$on${own.size}${first.key}", first.name + if (own.size > 1) " +${number.format(own.size - 1)}" else "", if (on) styles.selected else styles.main)
            val w = t.size.width.toFloat()
            val h = t.size.height.toFloat()
            // Under its point, beside its head or over it.
            val gap = (if (on) 17 else 14).dp.toPx()
            val sides = listOf(
                Offset(at.x - w / 2, at.y + 3.dp.toPx()), Offset(hit.at.x + gap, hit.at.y - h / 2), Offset(hit.at.x - gap - w, hit.at.y - h / 2), Offset(at.x - w / 2, hit.at.y - gap - h),
            ).map { Rect(it, Size(w, h)) }
            val box = sides.firstOrNull { space.fits(it) } ?: if (on) sides.firstOrNull { space.readable(it) } ?: sides.first() else continue
            space.take(box)
            name(t, box.topLeft, if (on) pinInk else scheme.onSurface)
            hit.label = box
        }
        for ((m, hit) in stops) {
            val on = here(m)
            val t = text("j$then$on${m.steps.first()}$selectedRoute", m.place?.let { nameOf(it) } ?: m.name, if (on) styles.selected else styles.main)
            hit.label = beside(t, hit.at, if (on) colors.ink(colors.route(player!!.route)) else scheme.onSurface, on, under = touring && on)
        }

        if (then) {
            for (p in map.powers.sortedByDescending { it.box.width * it.box.height }) {
                val extent = max(p.box.width, p.box.height) * cam.scale
                if (!sight.mayShow(p.box) || extent < 34.dp.toPx() || sight.front(p.x, p.y) < 0.4f) continue
                val big = extent > 150.dp.toPx()
                val t = text("w$big${p.name}", p.name, if (big) styles.power else styles.smallPower, ems(styles.power, 8.3f))
                val ink = colors.ink(colors.tone(p.tone))
                // At its own spot, or if a town is there, a little way off but still on its land.
                val at = cam.screen(p.x, p.y)
                val h = t.size.height * 0.8f
                val w = t.size.width * 0.45f
                val done = NEARBY.any { (dx, dy) ->
                    val spot = Offset(at.x + dx * w, at.y + dy * h)
                    val own = (dx == 0 && dy == 0) || cam.map(spot).let { m -> p.rings.any { it.contains(m.x, m.y) } }
                    own && centered(t, spot, ink, key = "power:${p.name}")
                } || (p.rings.size > 1 && p.rings.any { sight.front(it.box.centerX, it.box.centerY) > 0.4f && centered(t, cam.screen(it.box.centerX, it.box.centerY), ink, key = "power:${p.name}") })
                // Close in, the name's own spot may be off the screen: say whose land this is anyway.
                if (!done && !seen.contains(p.x, p.y) && p.rings.any { it.contains(cam.x, cam.y) }) {
                    centered(t, Offset(size.width / 2, top + t.size.height), ink, key = "power:${p.name}")
                }
            }
            for (p in map.peoples) {
                val color = when (p.branch) { "shem" -> branches.shem; "ham" -> branches.ham; else -> branches.japheth }
                centered(text("n${p.name}", p.name, styles.people, ems(styles.people, 8.5f)), where(p.x, p.y, WELL) ?: continue, color)
            }
        }
        for (s in spots) if (s.main && s.place.key != selectedPlace) label(s)
        if (then && pins.isEmpty()) for (e in map.elsewhere) {
            val at = where(e.x, e.y, WELL) ?: continue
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
                val at = where(c.x, c.y, WELL) ?: continue
                val name = countryNames[c.code]?.uppercase(Locale.forLanguageTag(lang)) ?: continue
                centered(text("c${c.code}", name, styles.country, ems(styles.country, 11f)), at, colors.border, if (then) 0.85f else 1f)
            }
        }
        // Mountains, seas, deserts and roads take what room is left.
        for (n in land.names) {
            if (zoom < n.from || (n.kind == "town" && !now && n.name("en").startsWith("Today")) || (n.kind == "peak" && landmarks.any { land.peakAt(it.place) == n })) continue
            val high = n.metres?.let { "\n" + metres.format(number.format(it)) }.orEmpty()
            val at = where(n.x, n.y, WELL) ?: continue
            val color = when (n.kind) { "sea", "river" -> colors.ink(colors.river); else -> colors.ink(colors.road) }
            val t = text("l${n.x},${n.y}", n.name(lang) + high, if (n.kind == "sea" || n.kind == "river") styles.water else styles.landscape, ems(styles.landscape, 9f))
            if (n.kind == "peak") {
                if (!space.claim(mark(at, 5.dp.toPx()))) continue
                peak(at, color, colors.land)
                beside(t, at, color, must = false)
            } else centered(t, at, color, 0.9f)
        }
        for (r in roads) {
            // Somewhere along the part of it that can be seen.
            for (part in listOf(0.5f, 0.3f, 0.7f, 0.15f, 0.85f)) {
                val d = r.way.length * part
                if (seen.contains(r.way.x(d), r.way.y(d)) && zoom > ROADS_FROM * 1.6f &&
                    beside(text("r${r.name(lang)}", r.name(lang), styles.road), cam.screen(r.way.x(d), r.way.y(d)), colors.ink(colors.road), must = false) != null) break
            }
        }
        for (s in spots) if (!s.main) label(s)
        scaleBar(cam, colors, km, if (sight.hilly) higher.format(number.format(sight.times.roundToInt())) else null) { text("km$it", it, styles.minor) }
        for ((at, own, _) in pinned.asReversed()) {
            val count = own.sumOf { it.count }
            pin(at, pin in own, pinColor, colors.land, if (count > 1) text("#$count", number.format(count), styles.pin) else null)
        }
        if (touring) traveller(player, cam, colors, walker, ship)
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
    val landmark = TextStyle(fontSize = 11.sp, lineHeight = 13.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, color = ink)
    val landscape = TextStyle(fontSize = 11.sp, lineHeight = 13.sp, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center, color = ink)
    val water = landscape.copy(fontSize = 11.5.sp)
    val road = landscape.copy(fontSize = 10.5.sp)
    val pin = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
    val country = TextStyle(fontSize = 10.sp, lineHeight = 12.5.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, color = ink)
}

/** Where the round head of a pin is that points to [at]; the chosen one is larger. */
private fun DrawScope.pinAt(at: Offset, on: Boolean) = Offset(at.x, at.y - (if (on) 24 else 19).dp.toPx())

/** A pin that points to [at], with the number of what happened there, or a dot for one thing. */
private fun DrawScope.pin(at: Offset, on: Boolean, color: Color, edge: Color, number: TextLayoutResult?) {
    val head = pinAt(at, on)
    val r = (if (on) 14 else 11).dp.toPx()
    val shape = Path().apply {
        arcTo(Rect(head.x - r, head.y - r, head.x + r, head.y + r), 150f, 240f, forceMoveTo = true)
        quadraticTo(head.x + r * 0.5f, head.y + r * 0.95f, at.x, at.y)
        quadraticTo(head.x - r * 0.5f, head.y + r * 0.95f, head.x - r * 0.866f, head.y + r * 0.5f)
        close()
    }
    drawPath(shape, edge, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
    drawPath(shape, color)
    if (number == null) drawCircle(Color.White, r * 0.36f, head)
    else drawText(number, color = Color.White, topLeft = Offset(head.x - number.size.width / 2f, head.y - number.size.height / 2f))
}

/** A small mountain standing on [at]. */
private fun DrawScope.peak(at: Offset, color: Color, edge: Color) {
    val w = 5.dp.toPx()
    val shape = Path().apply { moveTo(at.x, at.y - w * 1.5f); lineTo(at.x + w, at.y + w * 0.3f); lineTo(at.x - w, at.y + w * 0.3f); close() }
    drawPath(shape, edge, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
    drawPath(shape, color)
}

/** A drop of water: a spring, a well or a pool. */
private fun DrawScope.drop(at: Offset, color: Color, edge: Color) {
    val r = 4.2.dp.toPx()
    val shape = Path().apply {
        moveTo(at.x, at.y - r * 1.55f)
        cubicTo(at.x + r * 0.5f, at.y - r * 0.8f, at.x + r, at.y - r * 0.3f, at.x + r, at.y + r * 0.2f)
        cubicTo(at.x + r, at.y + r * 1.3f, at.x - r, at.y + r * 1.3f, at.x - r, at.y + r * 0.2f)
        cubicTo(at.x - r, at.y - r * 0.3f, at.x - r * 0.5f, at.y - r * 0.8f, at.x, at.y - r * 1.55f)
        close()
    }
    drawPath(shape, edge, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
    drawPath(shape, color)
}

/** A stone set up to remember something by. */
private fun DrawScope.stone(at: Offset, color: Color, edge: Color) {
    val w = 3.3.dp.toPx()
    val shape = Path().apply {
        moveTo(at.x - w * 1.15f, at.y + w * 1.5f)
        lineTo(at.x - w * 0.85f, at.y - w * 0.7f)
        cubicTo(at.x - w * 0.7f, at.y - w * 1.9f, at.x + w * 0.7f, at.y - w * 1.9f, at.x + w * 0.85f, at.y - w * 0.7f)
        lineTo(at.x + w * 1.15f, at.y + w * 1.5f)
        close()
    }
    drawPath(shape, edge, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
    drawPath(shape, color)
}

private fun DrawScope.diamond(at: Offset, r: Float, color: Color) {
    drawPath(Path().apply { moveTo(at.x, at.y - r); lineTo(at.x + r, at.y); lineTo(at.x, at.y + r); lineTo(at.x - r, at.y); close() }, color)
}

/** A round distance at the top left, under the buttons, true at the middle of the map. */
private fun DrawScope.scaleBar(cam: MapCamera, colors: MapColors, km: String, higher: String?, label: (String) -> TextLayoutResult) {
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
    // The leaning map says how much too high its hills are.
    if (higher == null) return
    val h = label(higher)
    val below = Offset(x, y + 4.dp.toPx())
    drawText(h, color = colors.land, topLeft = below, drawStyle = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
    drawText(h, color = colors.border, topLeft = below, drawStyle = Fill)
}

/** The era's journeys in one line; [open], also what to notice on its map. */
@Composable
private fun EraCard(atlas: Atlas, map: AtlasMap, mode: MapMode, open: Boolean, onOpen: (Boolean) -> Unit, onRoute: (AtlasRoute) -> Unit) {
    FloatingCard {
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

/** What is pinned on the map, by its places, for those who would rather choose from words. */
@Composable
private fun TopicCard(topic: RecordTopic, onPin: (RecordPin) -> Unit) {
    FloatingCard {
        Column(Modifier.padding(vertical = 6.dp)) {
            Text(stringResource(R.string.records_legend), Modifier.padding(start = 18.dp, top = 6.dp, end = 18.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(Codex.space.s),
            ) {
                for (p in topic.pins) Surface(onClick = { onPin(p) }, shape = Codex.pill, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Text(p.name, Modifier.heightIn(min = 40.dp).padding(horizontal = 14.dp, vertical = 9.dp), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/** A pinned place: what is recorded of it, and the way to its page. */
@Composable
private fun PinCard(p: RecordPin, lang: String, onClose: () -> Unit, onOpenVerse: (Int) -> Unit, onRecord: (String) -> Unit) {
    val first = p.records.first()
    val type = MaterialTheme.typography
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    FloatingCard {
        Column(Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 12.dp)) {
            CardTitle(p.name, null, onClose)
            Column(Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState()).padding(end = 12.dp)) {
                Text(stringResource(R.string.atlas_today, first.today ?: first.place?.todayIn(lang).orEmpty()), style = type.bodyMedium, color = quiet)
                for (r in p.records) {
                    if (r.items.isEmpty()) {
                        Text(r.name, Modifier.padding(top = Codex.space.m).semantics { heading() }, style = type.titleSmall)
                        Text(r.text, Modifier.padding(top = 2.dp), style = type.bodyMedium)
                        RefChips(r.refs, onOpenVerse)
                    }
                    for (i in r.items) {
                        Text(i.name, Modifier.padding(top = Codex.space.m).semantics { heading() }, style = type.titleSmall)
                        Text(i.text, Modifier.padding(top = 2.dp), style = type.bodyMedium)
                        RefChips(i.refs, onOpenVerse)
                    }
                    Pill(stringResource(R.string.records_read), { onRecord(r.key) }, Modifier.padding(top = Codex.space.s))
                }
            }
        }
    }
}

/** How high a place lies; near the sea that is not worth a word. */
@Composable
internal fun heightOf(metres: Int?, lang: String): String? = metres?.takeIf { abs(it) >= 30 }?.let {
    stringResource(if (it > 0) R.string.way_above else R.string.way_below, NumberFormat.getIntegerInstance(OwnTexts.numbers(lang)).format(abs(it)))
        .replaceFirstChar { c -> c.uppercase() }
}

/** What is at a place today, and in which country. */
internal fun AtlasPlace.todayIn(lang: String): String {
    val country = country?.let { Locale.Builder().setRegion(it).build().getDisplayCountry(Locale.forLanguageTag(lang)) }
    return listOfNotNull(today, country?.takeIf { it !in today }).joinToString(" · ")
}

/** A place: what happened there, where it is today and how far from Jerusalem. */
@Composable
private fun PlaceCard(p: AtlasPlace, atlas: Atlas, metres: Int?, photo: PlacePhoto?, lang: String, onClose: () -> Unit, onOpenVerse: (Int) -> Unit, onPhoto: () -> Unit) {
    val away = atlas.places[JERUSALEM]?.takeIf { it != p }?.let { j ->
        val d = Mercator.distanceKm(p.lat, p.lon, j.lat, j.lon)
        // What is in the city, or right beside it, is not away from it.
        if (d < 2) return@let null
        // Near ones to the kilometre, far ones only roughly.
        val step = if (d < 20) 1 else if (d < 200) 5 else 10
        stringResource(R.string.atlas_distance, NumberFormat.getIntegerInstance(OwnTexts.numbers(lang)).format((d / step).roundToInt() * step))
    }
    FloatingCard {
        Column(Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 12.dp)) {
            CardTitle(p.name, away, onClose)
            Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()).padding(end = 12.dp)) {
                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(Codex.space.m)) {
                    val enlarge = stringResource(R.string.place_photo)
                    if (photo != null) AssetPicture(
                        "places/${p.key}.webp", PLACE_LOOK, 84.dp,
                        Modifier.clickable(onClickLabel = enlarge, role = Role.Image, onClick = onPhoto).semantics { contentDescription = enlarge },
                    )
                    Column {
                        p.meaning?.let { Text(it, Modifier.padding(bottom = 4.dp), style = MaterialTheme.typography.titleSmall, color = Codex.colors.rubric) }
                        Text(
                            stringResource(R.string.atlas_today, p.todayIn(lang)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        heightOf(metres, lang)?.let { Text(it, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
                p.story?.let { Text(it, Modifier.padding(top = Codex.space.s), style = MaterialTheme.typography.bodyMedium) }
                p.note?.let { Text(it, Modifier.padding(top = Codex.space.s), style = MaterialTheme.typography.bodyMedium) }
                RefChips(p.refs, onOpenVerse)
            }
        }
    }
}

/** A kingdom: whose places are on this map, and in which countries they are today. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PowerCard(p: AtlasPower, map: AtlasMap, lang: String, onClose: () -> Unit, onPlace: (String) -> Unit) {
    val here = remember(p, map) { map.spots.map { it.place }.filter { s -> p.rings.any { it.contains(s.x, s.y) } } }
    val countries = remember(here, lang) {
        val locale = Locale.forLanguageTag(lang)
        here.mapNotNull { it.country }.distinct().joinToString(", ") { Locale.Builder().setRegion(it).build().getDisplayCountry(locale) }
    }
    FloatingCard {
        Column(Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 12.dp)) {
            CardTitle(p.name, map.moment, onClose)
            Column(Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState()).padding(end = 12.dp)) {
                Text(stringResource(R.string.atlas_note), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (here.isNotEmpty()) {
                    Text(stringResource(R.string.atlas_places_here), Modifier.padding(top = Codex.space.m), style = MaterialTheme.typography.labelMedium, color = Codex.colors.rubric)
                    FlowRow(Modifier.padding(top = Codex.space.xs), horizontalArrangement = Arrangement.spacedBy(Codex.space.s), verticalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                        for (s in here) Surface(onClick = { onPlace(s.key) }, shape = Codex.pill, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Text(s.name, Modifier.padding(horizontal = 14.dp, vertical = 9.dp), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (countries.isNotEmpty()) Text(
                        stringResource(R.string.atlas_today, countries), Modifier.padding(top = Codex.space.m),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun TextCard(title: String, label: String, text: String, onClose: () -> Unit) {
    FloatingCard {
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
                LegendRow(stringResource(R.string.atlas_legend_landmark)) {
                    stone(center.copy(x = size.width * 0.25f), event, colors.land)
                    drop(center.copy(x = size.width * 0.75f), colors.ink(colors.river), colors.land)
                }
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
                LegendRow(stringResource(R.string.atlas_legend_road)) {
                    drawLine(
                        colors.road, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.6.dp.toPx(), StrokeCap.Round,
                        PathEffect.dashPathEffect(floatArrayOf(0.1f, 4.dp.toPx())),
                    )
                }
                LegendRow(stringResource(R.string.atlas_legend_peak)) { peak(center, colors.ink(colors.road), colors.land) }
                Text(stringResource(R.string.atlas_note_borders), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.atlas_hills_note), style = MaterialTheme.typography.bodySmall)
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
