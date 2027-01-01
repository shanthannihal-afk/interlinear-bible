package org.openinterlinear.bible.ui.objects

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.opengl.Matrix
import android.view.Surface as Turned
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.BibleObject
import org.openinterlinear.bible.data.Find
import org.openinterlinear.bible.data.Named
import org.openinterlinear.bible.data.ObjectStore
import org.openinterlinear.bible.data.ObjectStore.State
import org.openinterlinear.bible.three.Mesh
import org.openinterlinear.bible.three.Shot
import org.openinterlinear.bible.ui.guide.RefChips
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.FloatingCard
import org.openinterlinear.bible.ui.theme.FloatingRound
import org.openinterlinear.bible.ui.theme.GoldProgress
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.footEdges
import org.openinterlinear.bible.ui.theme.safeEdges
import org.openinterlinear.bible.ui.theme.steerable
import org.openinterlinear.bible.ui.theme.wantsStillness
import org.openinterlinear.bible.ui.theme.zoomByWheel
import org.openinterlinear.bible.ui.uiLanguage

/** Turning it in the hand, watching it being made, standing beside it, or that through a headset. */
private enum class Way { LOOK, BUILD, STAND, HEADSET }

/** A phone held sideways has less height than this; the card then stands beside the model. */
internal val LOW = 480.dp

/** The person beside an object is this tall, in metres. */
private const val PERSON = 1.7f

/**
 * One object of the Bible in 3D, on the whole screen: turned with a finger, opened, built up step
 * by step, or seen at its true size from the eyes of someone who stands beside it.
 */
@Composable
fun ObjectScreen(container: AppContainer, key: String, onBack: () -> Unit, onOpenVerse: (Int) -> Unit, onFind: (String) -> Unit, onCompare: () -> Unit, onOther: (String) -> Unit) {
    val lang = uiLanguage()
    val store = container.objects
    val objects by produceState<List<BibleObject>?>(null, lang) { value = store.objects(lang) }
    val finds by produceState(emptyList<Find>(), lang, key) { value = store.finds(lang).filter { key in it.objects } }
    val states by store.states.collectAsStateWithLifecycle()
    val item = objects?.firstOrNull { it.key == key }
    if (item == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { if (objects == null) CircularProgressIndicator() }
        return
    }
    val state = states[key]
    // The person is small and comes with the first model; without it the model is still shown.
    val person = states[ObjectStore.PERSON]
    if (state == State.Ready && person !is State.Downloading) Viewer(
        store, item, objects?.firstOrNull { it.key == item.other }, finds, onBack, onOpenVerse, onFind, onCompare.takeIf { key in store.houses }, onOther,
    )
    else ToFetch(store, item, if (state == State.Ready) person else state, onBack)
}

/** Before the model is on the phone: what it is, and the way to get it. */
@Composable
internal fun ToFetch(store: ObjectStore, item: BibleObject, state: State?, onBack: () -> Unit) {
    val failed by store.failed.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().windowInsetsPadding(safeEdges())) {
        Box(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            FloatingRound(rememberVectorPainter(Icons.AutoMirrored.Filled.ArrowBack), stringResource(R.string.action_back), onClick = onBack)
        }
        Column(
            Modifier.align(Alignment.Center).widthIn(max = 480.dp).verticalScroll(rememberScrollState()).padding(horizontal = Codex.space.xl, vertical = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ObjectPicture(item, 160.dp)
            Text(item.name, Modifier.padding(top = Codex.space.l).semantics { heading() }, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(item.short, Modifier.padding(top = Codex.space.s), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            val size = stringResource(R.string.objects_size_mb, store.left(item.files) / 1_000_000f)
            if (state is State.Downloading) {
                GoldProgress(state.progress, Modifier.padding(top = Codex.space.xl))
                Pill(stringResource(R.string.bibles_stop), { store.cancel(item.key) }, Modifier.padding(top = Codex.space.m))
            } else if (state != null) {
                Pill(
                    stringResource(R.string.objects_download, size),
                    { store.clearFailure(); store.download(item.key) },
                    Modifier.padding(top = Codex.space.xl), icon = painterResource(R.drawable.ic_model), emphasized = true,
                )
                Text(stringResource(if (failed) R.string.bibles_error_network else R.string.objects_download_note), Modifier.padding(top = Codex.space.m),
                    style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                    color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** How far the building has come. During step n [built] goes from n to n + 1. */
private class Builder(val steps: Int) {
    var built by mutableFloatStateOf(0f)
        private set
    var playing by mutableStateOf(false)
        private set
    private var job: Job? = null
    val step: Int get() = built.toInt().coerceIn(0, steps - 1)
    val finished: Boolean get() = built >= steps - 0.01f

    /** [pause] is how long to stay with a step, so that its words can be read. */
    fun play(scope: CoroutineScope, pause: (Int) -> Long) {
        stop()
        if (finished) built = 0f
        playing = true
        job = scope.launch {
            try {
                while (true) {
                    val s = step
                    val end = s + PLACED
                    if (built < end) animate(built, end, animationSpec = tween(((end - built) * 2600).toInt(), easing = LinearEasing)) { v, _ -> built = v }
                    if (s == steps - 1) break
                    delay(pause(s))
                    built = s + 1f
                }
                built = steps.toFloat()
            } finally {
                playing = false
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        playing = false
    }

    /** The finger is on the line. */
    fun goTo(at: Float) {
        stop()
        built = at.coerceIn(0f, steps.toFloat())
    }

    /** To the moment when step [s] stands finished. */
    fun show(s: Int) = goTo(s.coerceIn(0, steps - 1) + PLACED)

    private companion object {
        /** Everything of a step is in its place, and the next has not begun. */
        const val PLACED = 0.999f
    }
}

@Composable
private fun Viewer(
    store: ObjectStore, item: BibleObject, other: BibleObject?, finds: List<Find>,
    onBack: () -> Unit, onOpenVerse: (Int) -> Unit, onFind: (String) -> Unit, onCompare: (() -> Unit)?, onOther: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val files = remember(item.key) { listOf(store.file(item.key), store.file(ObjectStore.PERSON)) }
    val loaded = remember(item.key) { Loaded3d() }
    val camera = remember(item.key) { ObjectCamera(item.yaw, item.pitch, item.zoom) }
    var way by rememberSaveable { mutableStateOf(Way.LOOK) }
    var opened by rememberSaveable { mutableStateOf(false) }
    var beside by rememberSaveable { mutableStateOf(false) }
    var reading by rememberSaveable { mutableStateOf(false) }
    var turning by rememberSaveable { mutableStateOf(true) }
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val mark = item.marks.firstOrNull { it.key == chosen }
    var dark by rememberSaveable { mutableStateOf(false) }
    val dusk = remember { Animatable(if (dark) 1f else 0f) }
    LaunchedEffect(dark) { dusk.animateTo(if (dark) 1f else 0f, tween(1800)) }
    // The cloud gives way while the reader looks at one of the groups below it.
    val veil = animateFloatAsState(if (mark != null && mark.key != "cloud") 0.2f else 1f, tween(700), label = "veil")
    val lid = remember { Animatable(if (opened) 1f else 0f) }
    LaunchedEffect(opened) { lid.animateTo(if (opened) 1f else 0f, tween(1200)) }
    val mesh = loaded.mesh
    /** How far the view has gone to the person who stands before something great. */
    val near = remember { Animatable(0f) }
    LaunchedEffect(beside, mesh, camera) {
        camera.before = beside && mesh?.let(camera::isGreat) == true
        near.animateTo(if (camera.before) 1f else 0f, tween(900))
    }
    val builder = remember(mesh) { mesh?.let { Builder(it.steps) } }
    val walker = remember(mesh) { mesh?.let { WalkCamera(it, item.enter) } }
    var card by remember { mutableStateOf(IntSize.Zero) }
    var title by remember { mutableIntStateOf(0) }
    val night = Codex.colors.night || (Codex.colors.plain && MaterialTheme.colorScheme.surface == Color.Black)
    val backdrop = remember(night) { if (night) floatArrayOf(0.030f, 0.026f, 0.021f) else floatArrayOf(0.62f, 0.56f, 0.46f) }

    val choose = { m: Named ->
        builder?.stop()
        way = Way.LOOK
        chosen = m.key
        mesh?.let { if (m.key == "cloud") camera.home(scope) else camera.lookAt(scope, it, m.look, NEAR_MARK, 30f) }
        Unit
    }
    val unchoose = {
        chosen = null
        // Back to the whole, unless the reader has turned to something else.
        if (!camera.touched) camera.home(scope)
    }
    val leave = {
        when (way) {
            Way.HEADSET -> way = Way.STAND
            Way.LOOK -> if (mark != null) unchoose() else onBack()
            else -> {
                builder?.stop()
                way = Way.LOOK
            }
        }
    }
    BackHandler(enabled = way != Way.LOOK || mark != null, onBack = leave)

    val outside = way == Way.STAND || way == Way.HEADSET
    val sensed = outside && (turning || way == Way.HEADSET) && rememberCanTurn(context)
    if (walker != null) PhoneTurns(sensed, walker)
    if (way == Way.HEADSET) Headset()
    KeepAwake(outside || builder?.playing == true)
    if (dark) LightBars()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val low = maxHeight < LOW
        val maxText = maxHeight * if (low) 0.42f else 0.34f
        val covered = if (low || outside) 0 else card.height
        val aside = if (low && !outside) card.width else 0
        fun eye(m: Mesh, person: FloatArray?) = camera.eye(m, loaded.width, loaded.height, covered, raised(m) * lid.value, person, near.value, aside, if (low || outside) 0 else title)
        val shot: () -> Shot? = {
            val m = loaded.mesh
            if (m == null || walker == null || builder == null) null
            else if (outside) Shot(walker.eye(if (way == Way.HEADSET) 88f else 62f), backdrop, lid.value, outdoors = true, stereo = way == Way.HEADSET, night = dusk.value)
            else {
                val person = if ((beside || near.value > 0) && loaded.person != null && way == Way.LOOK) personBeside(m, camera.isGreat(m)) else null
                Shot(
                    eye(m, person), backdrop, lid.value,
                    built = if (way == Way.BUILD) builder.built else 1000f, person = person, lamps = camera.yaw, night = dusk.value, veil = veil.value,
                )
            }
        }
        val describe = stringResource(R.string.objects_picture, item.name)
        val left = stringResource(R.string.objects_turn_left)
        val right = stringResource(R.string.objects_turn_right)
        // A finger that comes down on a name can turn the model too.
        Box(
            Modifier.fillMaxSize().then(
                if (way == Way.HEADSET && walker != null) Modifier.walkWhileHeld(walker)
                else if (way == Way.STAND && walker != null) Modifier.lookRound(walker)
                else Modifier.turnByHand(camera, scope).zoomByWheel(camera) { by, _ -> camera.pinch(by, Offset.Zero, 0f) },
            ).steerable(),
        ) {
            ObjectView(
                files, loaded, shot,
                Modifier.fillMaxSize().semantics {
                    contentDescription = describe
                    customActions = listOf(
                        CustomAccessibilityAction(left) { camera.turnBy(scope, 45f); true },
                        CustomAccessibilityAction(right) { camera.turnBy(scope, -45f); true },
                    )
                },
            )
            if (item.marks.isNotEmpty() && !outside && loaded.drawn) MarksOver(
                item.marks, chosen, covered, { loaded.mesh?.let { eye(it, null) } }, { if (way == Way.BUILD) builder?.step ?: 0 else Int.MAX_VALUE }, choose,
            )
        }
        if (way == Way.HEADSET) {
            Box(Modifier.align(Alignment.TopStart).padding(12.dp)) {
                FloatingRound(rememberVectorPainter(Icons.Default.Close), stringResource(R.string.objects_leave_headset), onClick = leave)
            }
            return@BoxWithConstraints
        }
        if (loaded.broken) Text(stringResource(R.string.objects_broken), Modifier.align(Alignment.Center).padding(48.dp), textAlign = TextAlign.Center)
        else if (!loaded.drawn) CircularProgressIndicator(Modifier.align(Alignment.Center))

        // The buttons over the card.
        Column(
            Modifier.align(Alignment.BottomEnd).offset { IntOffset(0, if (low) 0 else -card.height) }
                .windowInsetsPadding(footEdges(above = !low)).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            if (!outside) {
                if (camera.touched) FloatingRound(painterResource(R.drawable.ic_fit), stringResource(R.string.objects_home)) { camera.home(scope) }
                FloatingRound(rememberVectorPainter(Icons.Default.Add), stringResource(R.string.family_zoom_in)) { camera.zoomBy(scope, 1.5f) }
                FloatingRound(painterResource(R.drawable.ic_remove), stringResource(R.string.family_zoom_out)) { camera.zoomBy(scope, 1 / 1.5f) }
            }
        }
        if (way == Way.STAND && walker != null) WalkPad(
            walker,
            Modifier.align(Alignment.BottomEnd).offset { IntOffset(0, if (low) 0 else -card.height) }
                .windowInsetsPadding(footEdges(above = !low)).padding(16.dp),
        )

        Box(
            Modifier.align(if (low) Alignment.BottomStart else Alignment.BottomCenter)
                .onSizeChanged { card = it }.windowInsetsPadding(footEdges())
                .widthIn(max = if (low) 400.dp else 560.dp).fillMaxWidth().padding(10.dp),
        ) {
            when {
                way == Way.BUILD && builder != null -> BuildCard(item, builder, scope, maxText, onOpenVerse)
                mark != null && way == Way.LOOK -> MarkCard(store, item.marks, mark, maxText, choose, unchoose, onOpenVerse)
                way == Way.STAND -> StandCard(item, sensed, rememberCanTurn(context), { turning = !turning }) { way = Way.HEADSET }
                else -> LookCard(
                    item, other, finds, mesh, opened, beside, dark, reading, maxText,
                    onOpened = {
                        opened = !opened
                        // The walls of something great rise far above a person: to see inside, all of it comes into view.
                        if (opened && beside && mesh?.let(camera::isGreat) == true) {
                            beside = false
                            camera.home(scope)
                        }
                        val best = item.inside
                        if (!opened) camera.home(scope)
                        else if (best != null) camera.move(scope, best[0], best[1], best[2], Offset(best[3], best[4]), 1600)
                        // From above one sees more of what is inside.
                        else if (camera.pitch < 50f) camera.move(scope, pitch = 56f, millis = 1200)
                    },
                    onBuild = {
                        way = Way.BUILD
                        reading = false
                        if (opened) camera.home(scope)
                        opened = false
                        if (!context.wantsStillness()) builder?.play(scope) { s -> readingTime(item, s) } else builder?.show(0)
                    },
                    onBeside = {
                        beside = !beside
                        // The view goes to them, or back to all of it: not from where the reader had turned it.
                        if (mesh?.let(camera::isGreat) == true) {
                            opened = false
                            camera.home(scope)
                        }
                    }, onStand = { way = Way.STAND; reading = false },
                    onReading = { reading = !reading }, onOpenVerse = onOpenVerse, onFind = onFind, onCompare = onCompare, onOther = onOther, onMark = choose, onDark = { dark = !dark },
                )
            }
        }

        Row(
            Modifier.fillMaxWidth().onSizeChanged { title = it.height }
                .windowInsetsPadding(safeEdges().only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            FloatingRound(rememberVectorPainter(Icons.AutoMirrored.Filled.ArrowBack), stringResource(R.string.action_back), onClick = leave)
            val colors = MaterialTheme.colorScheme
            Surface(Modifier.weight(1f, fill = false), shape = Codex.pill, color = colors.surfaceContainerLow, shadowElevation = 4.dp) {
                Column(Modifier.heightIn(min = 46.dp).padding(horizontal = 18.dp, vertical = 4.dp), verticalArrangement = Arrangement.Center) {
                    Text(item.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(item.original, style = MaterialTheme.typography.labelSmall, color = Codex.colors.rubric, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** How long the words of step [s] take to read. */
private fun readingTime(item: BibleObject, s: Int) = (1200L + (item.steps.getOrNull(s)?.text?.length ?: 0) * 38L).coerceAtMost(8000)

/** How far an opened object reaches above itself. */
internal fun raised(mesh: Mesh) = mesh.parts.maxOf { it.lift?.get(1) ?: 0f }

/** A person at the left, a step away from [mesh] and a little before its middle; before a [great] one near the middle of its front, where nothing hides them. */
private fun personBeside(mesh: Mesh, great: Boolean) =
    if (great) floatArrayOf((mesh.low[0] + mesh.high[0]) / 2 + ((mesh.high[0] - mesh.low[0]) * 0.15f).coerceAtMost(7f), 0f, mesh.high[2] + 0.75f, 12f)
    else floatArrayOf(mesh.low[0] - 0.75f, 0f, (mesh.high[2] * 0.6f).coerceAtMost(3f), 12f)

internal fun Modifier.turnByHand(camera: ObjectCamera, scope: CoroutineScope) = pointerInput(camera) {
    var lastTap = 0L
    var lastPlace = Offset.Zero
    awaitEachGesture {
        val first = awaitFirstDown(requireUnconsumed = false)
        camera.stop()
        val speed = VelocityTracker().apply { addPointerInputChange(first) }
        var fingers = 1
        var way = Offset.Zero
        var dragging = false
        do {
            val event = awaitPointerEvent()
            val down = event.changes.filter { it.pressed }
            if (down.size >= 2) {
                fingers = 2
                dragging = true
                camera.pinch(event.calculateZoom(), event.calculatePan(), size.height.toFloat())
            } else if (down.size == 1 && fingers == 1) {
                val change = down[0]
                speed.addPointerInputChange(change)
                val d = change.positionChange()
                way += d
                if (dragging) camera.turn(d, size.height.toFloat())
                else if (way.getDistance() > viewConfiguration.touchSlop) dragging = true
            }
            if (dragging) event.changes.forEach { if (it.positionChanged()) it.consume() }
        } while (event.changes.any { it.pressed })
        if (dragging) {
            if (fingers == 1) speed.calculateVelocity().let { camera.fling(scope, Offset(it.x, it.y), size.height.toFloat()) }
        } else {
            // Two taps: nearer, or back to the whole.
            val now = first.uptimeMillis
            if (now - lastTap < viewConfiguration.doubleTapTimeoutMillis && (first.position - lastPlace).getDistance() < 48.dp.toPx()) {
                if (camera.zoom > 1.4f) camera.home(scope) else camera.zoomBy(scope, 2.4f)
                lastTap = 0
            } else lastTap = now
            lastPlace = first.position
        }
    }
}

private fun Modifier.lookRound(walker: WalkCamera) = pointerInput(walker) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            val pan = event.calculatePan()
            walker.look(pan.x, pan.y, size.height.toFloat())
            event.changes.forEach { if (it.positionChanged()) it.consume() }
        } while (event.changes.any { it.pressed })
    }
}

/** With the phone in a headset: touching the screen (or the headset's button) walks forward. */
private fun Modifier.walkWhileHeld(walker: WalkCamera) = pointerInput(walker) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var last = System.nanoTime()
        do {
            val event = withTimeoutOrNull(16) { awaitPointerEvent() }
            val now = System.nanoTime()
            walker.walk((now - last) / 1e9f * walker.pace, 0f)
            last = now
        } while (event == null || event.changes.any { it.pressed })
    }
}

/** A pad to walk with: the way the thumb leans is the way one goes. */
@Composable
private fun WalkPad(walker: WalkCamera, modifier: Modifier) {
    var lean by remember { mutableStateOf(Offset.Zero) }
    val moving = lean != Offset.Zero
    LaunchedEffect(moving, walker) {
        if (!moving) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            val step = (now - last) / 1e9f * walker.pace
            last = now
            walker.walk(-lean.y * step, lean.x * step)
        }
    }
    val colors = MaterialTheme.colorScheme
    val describe = stringResource(R.string.objects_walk)
    val ahead = stringResource(R.string.objects_walk_ahead)
    val back = stringResource(R.string.objects_walk_back)
    Box(
        modifier.size(112.dp).steerable(pad = true).clip(CircleShape).background(colors.surfaceContainerLow.copy(alpha = 0.72f))
            .semantics {
                contentDescription = describe
                customActions = listOf(
                    CustomAccessibilityAction(ahead) { walker.walk(walker.pace, 0f); true },
                    CustomAccessibilityAction(back) { walker.walk(-walker.pace, 0f); true },
                )
            }
            .pointerInput(walker) {
                awaitEachGesture {
                    val reach = size.width / 2f
                    fun to(p: Offset) = ((p - Offset(reach, reach)) / (reach * 0.7f)).let { d -> d.getDistance().let { if (it > 1) d / it else d } }
                    val down = awaitFirstDown()
                    down.consume()
                    lean = to(down.position)
                    try {
                        do {
                            val event = awaitPointerEvent()
                            event.changes.firstOrNull { it.id == down.id }?.let { lean = to(it.position); it.consume() }
                        } while (event.changes.any { it.pressed })
                    } finally {
                        lean = Offset.Zero
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.offset { IntOffset((lean.x * 32.dp.toPx()).roundToInt(), (lean.y * 32.dp.toPx()).roundToInt()) }
                .size(48.dp).clip(CircleShape).background(colors.primary),
            contentAlignment = Alignment.Center,
        ) { Icon(painterResource(R.drawable.ic_walk), contentDescription = null, tint = colors.onPrimary) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LookCard(
    item: BibleObject, other: BibleObject?, finds: List<Find>, mesh: Mesh?, opened: Boolean, beside: Boolean, dark: Boolean, reading: Boolean, maxText: Dp,
    onOpened: () -> Unit, onBuild: () -> Unit, onBeside: () -> Unit, onStand: () -> Unit, onReading: () -> Unit, onOpenVerse: (Int) -> Unit, onFind: (String) -> Unit, onCompare: (() -> Unit)?,
    onOther: (String) -> Unit, onMark: (Named) -> Unit, onDark: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    FloatingCard {
        Column(Modifier.padding(start = Codex.space.l, end = Codex.space.xs, top = Codex.space.xs, bottom = Codex.space.m)) {
            val toggle = stringResource(if (reading) R.string.atlas_less else R.string.objects_about)
            Row(Modifier.clickable(onClickLabel = toggle, onClick = onReading), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                    Text(item.measure, style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.objects_model_note), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                IconButton(onClick = onReading, Modifier.size(48.dp)) {
                    Icon(if (reading) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp, contentDescription = toggle, tint = colors.onSurfaceVariant)
                }
            }
            if (reading) Column(Modifier.weight(1f, fill = false).heightIn(max = maxText).verticalScroll(rememberScrollState()).padding(end = Codex.space.m)) {
                Text(item.about, style = MaterialTheme.typography.bodyMedium)
                if (item.marks.isNotEmpty()) {
                    Eyebrow(stringResource(R.string.marks_title), Modifier.padding(top = Codex.space.m, bottom = Codex.space.xs))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Codex.space.s), verticalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                        for (m in item.marks) Pill(m.name, { onMark(m) })
                    }
                }
                Eyebrow(stringResource(R.string.objects_unsure), Modifier.padding(top = Codex.space.m, bottom = Codex.space.xs))
                Text(item.unsure, style = MaterialTheme.typography.bodyMedium)
                RefChips(item.refs, onOpenVerse, Modifier.padding(top = Codex.space.s))
                if (finds.isNotEmpty()) {
                    Eyebrow(stringResource(R.string.finds_title), Modifier.padding(top = Codex.space.m, bottom = Codex.space.xs))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Codex.space.s), verticalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                        for (f in finds) Pill(f.name, { onFind(f.key) }, icon = painterResource(R.drawable.ic_picture))
                    }
                }
                if (item.sources.isNotEmpty()) {
                    Eyebrow(stringResource(R.string.objects_sources), Modifier.padding(top = Codex.space.m, bottom = Codex.space.xs))
                    for (s in item.sources) Text(s, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            } else FlowRow(
                Modifier.padding(top = Codex.space.xs, end = Codex.space.m),
                horizontalArrangement = Arrangement.spacedBy(Codex.space.s), verticalArrangement = Arrangement.spacedBy(Codex.space.s),
            ) {
                if (mesh?.opens == true) Pill(stringResource(if (opened) R.string.objects_close else R.string.objects_open), onOpened, icon = painterResource(R.drawable.ic_inside), emphasized = opened)
                if (onCompare != null) Pill(stringResource(R.string.compare_title), onCompare, icon = painterResource(R.drawable.ic_both))
                if (mesh?.fire != null) Pill(stringResource(R.string.objects_night), onDark, icon = painterResource(R.drawable.ic_moon), emphasized = dark)
                if (other != null) Pill(other.name, { onOther(other.key) }, icon = painterResource(R.drawable.ic_both))
                if (item.steps.size > 1) Pill(stringResource(if (item.marks.isEmpty()) R.string.objects_build else R.string.objects_steps), onBuild, icon = if (item.marks.isEmpty()) painterResource(R.drawable.ic_build) else rememberVectorPainter(Icons.Default.PlayArrow))
                if (mesh != null && mesh.high[1] > SMALL && mesh.high[0] - mesh.low[0] < TOO_WIDE) {
                    // Where there are people already nobody needs to be put beside them.
                    if (item.marks.isEmpty()) Pill(stringResource(R.string.objects_person), onBeside, icon = painterResource(R.drawable.ic_person), emphasized = beside)
                    Pill(stringResource(R.string.objects_stand), onStand, icon = painterResource(R.drawable.ic_eye))
                }
            }
        }
    }
}

/** Something lower than this is not compared with a person, nor looked at from a person's height. */
private const val SMALL = 0.3f

/** What is wider than this many metres is a plan rather than a thing: its banners are far larger than life. */
private const val TOO_WIDE = 250f

/** How near one comes to something that has a name. */
private const val NEAR_MARK = 2.6f

@Composable
private fun BuildCard(item: BibleObject, builder: Builder, scope: CoroutineScope, maxText: Dp, onOpenVerse: (Int) -> Unit) {
    val s = builder.step
    val step = item.steps.getOrNull(s)
    FloatingCard {
        Column(Modifier.padding(start = 6.dp, end = Codex.space.m, top = 6.dp, bottom = Codex.space.s)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledIconButton(onClick = { if (builder.playing) builder.stop() else builder.play(scope) { readingTime(item, it) } }, Modifier.size(48.dp)) {
                    when {
                        builder.playing -> Icon(painterResource(R.drawable.ic_pause), contentDescription = stringResource(R.string.atlas_pause))
                        builder.finished -> Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.objects_build_again))
                        else -> Icon(Icons.Default.PlayArrow, contentDescription = stringResource(R.string.objects_build))
                    }
                }
                Slider(
                    builder.built, builder::goTo, Modifier.weight(1f).padding(horizontal = Codex.space.s),
                    valueRange = 0f..builder.steps.toFloat(),
                )
                IconButton(onClick = { builder.show(s - 1) }, Modifier.size(40.dp, 48.dp), enabled = s > 0) {
                    Icon(painterResource(R.drawable.ic_previous), contentDescription = stringResource(R.string.objects_step_back))
                }
                IconButton(onClick = { builder.show(s + 1) }, Modifier.size(40.dp, 48.dp), enabled = s < builder.steps - 1) {
                    Icon(painterResource(R.drawable.ic_next), contentDescription = stringResource(R.string.objects_step_on))
                }
            }
            key(s) {
                Column(Modifier.weight(1f, fill = false).heightIn(max = maxText).verticalScroll(rememberScrollState()).padding(start = 10.dp, bottom = Codex.space.xs)) {
                    Eyebrow(stringResource(R.string.objects_step, s + 1, builder.steps))
                    if (step != null) {
                        Text(step.text, Modifier.padding(top = Codex.space.xs).semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyMedium, minLines = 2)
                        RefChips(step.refs, onOpenVerse)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StandCard(item: BibleObject, turning: Boolean, canTurn: Boolean, onTurning: () -> Unit, onHeadset: () -> Unit) {
    FloatingCard {
        Column(Modifier.padding(horizontal = Codex.space.l, vertical = Codex.space.m)) {
            Text(item.measure, style = MaterialTheme.typography.titleSmall)
            Text(stringResource(if (turning) R.string.objects_stand_turn else R.string.objects_stand_drag), Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (canTurn) FlowRow(
                Modifier.padding(top = Codex.space.s),
                horizontalArrangement = Arrangement.spacedBy(Codex.space.s), verticalArrangement = Arrangement.spacedBy(Codex.space.s),
            ) {
                Pill(stringResource(R.string.objects_turning), onTurning, icon = painterResource(R.drawable.ic_eye), emphasized = turning)
                Pill(stringResource(R.string.objects_headset), onHeadset, icon = painterResource(R.drawable.ic_goggles))
            }
        }
    }
}

private fun sensors(context: Context) = context.getSystemService(SensorManager::class.java)
private fun turnSensor(m: SensorManager?) = m?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR) ?: m?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

/** Whether this phone feels how it is held. */
@Composable
private fun rememberCanTurn(context: Context) = remember { turnSensor(sensors(context)) != null }

/** While [on], [walker] looks the way the phone is held. */
@Composable
private fun PhoneTurns(on: Boolean, walker: WalkCamera) {
    val view = LocalView.current
    val context = LocalContext.current
    DisposableEffect(on, walker) {
        val manager = sensors(context)
        val sensor = turnSensor(manager)
        if (!on || sensor == null) {
            walker.phone = null
            return@DisposableEffect onDispose { }
        }
        val raw = FloatArray(16)
        val held = FloatArray(16)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(raw, event.values.copyOf(minOf(event.values.size, 4)))
                // The picture stays upright whichever way the screen is turned.
                val (x, y) = when (view.display?.rotation) {
                    Turned.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                    Turned.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                    Turned.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                    else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                }
                SensorManager.remapCoordinateSystem(raw, x, y, held)
                // Android's rows are OpenGL's columns, which turns the matrix round: from the world
                // to the phone, as wanted. In Android's world z is up, in the model's y.
                val turn = held.copyOf()
                Matrix.rotateM(turn, 0, 90f, 1f, 0f, 0f)
                walker.sense(turn)
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        manager?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { manager?.unregisterListener(listener) }
    }
}

/** The clock and the signs beside it in white, as the picture behind them is dark. */
@Composable
private fun LightBars() {
    val window = LocalContext.current.activity()?.window ?: return
    DisposableEffect(window) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        val before = bars.isAppearanceLightStatusBars
        bars.isAppearanceLightStatusBars = false
        onDispose { bars.isAppearanceLightStatusBars = before }
    }
}

@Composable
private fun KeepAwake(on: Boolean) {
    val view = LocalView.current
    DisposableEffect(on) {
        view.keepScreenOn = on
        onDispose { view.keepScreenOn = false }
    }
}

/** Sideways and without the phone's bars, for as long as the phone is in a headset. */
@Composable
private fun Headset() {
    val activity = LocalContext.current.activity() ?: return
    DisposableEffect(activity) {
        val bars = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(WindowInsetsCompat.Type.systemBars())
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            bars.show(WindowInsetsCompat.Type.systemBars())
            // Turning the screen starts the activity again; only leaving the headset turns it back.
            if (!activity.isChangingConfigurations) activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
}

private tailrec fun Context.activity(): Activity? = this as? Activity ?: (this as? ContextWrapper)?.baseContext?.activity()
