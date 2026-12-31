package org.openinterlinear.bible.ui.family

import androidx.compose.runtime.saveable.listSaver
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Era
import org.openinterlinear.bible.data.Family
import org.openinterlinear.bible.data.Kin
import org.openinterlinear.bible.data.Person
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.CodexTopBar
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.barEdges
import org.openinterlinear.bible.ui.theme.footEdges
import org.openinterlinear.bible.ui.theme.steerable
import org.openinterlinear.bible.ui.theme.zoomByWheel
import org.openinterlinear.bible.ui.uiLanguage

/** Width of a column and height of a generation at zoom 1. */
private val COL = 104.dp
private val GEN = 72.dp

/** The tree's people in drawing order, with their places in pixels at zoom 1. */
private class TreeModel(family: Family, colPx: Float, val genPx: Float, val names: PersonNames, captions: (Person) -> String?) {
    val people = family.people.filter { it.placed }
    val size = people.size
    private val index = people.withIndex().associate { (i, p) -> p.id to i }
    private val margin = colPx
    val wx = FloatArray(size) { people[it].x * colPx + margin }
    val wy = FloatArray(size) { people[it].y * genPx + margin }
    val parent = IntArray(size) { people[it].parent?.let { id -> index[id] } ?: -1 }
    val link = IntArray(size) { people[it].link }
    val label = Array(size) { names[people[it]] }
    val caption = Array(size) { captions(people[it]) }
    val width = (wx.maxOrNull() ?: 0f) + 2 * margin
    val height = (wy.maxOrNull() ?: 0f) + margin + genPx

    /** The line to Jesus first, then kings, people found outside the Bible, and the most mentioned. */
    val order: IntArray = people.indices.sortedByDescending { i ->
        val p = people[i]
        (if (p.onLine) 100_000 else 0) + (if (p.king) 20_000 else 0) + (if (p.found != null) 5_000 else 0) + p.verses
    }.toIntArray()

    /** Second parents on the lines to Jesus (Heli in Luke's list), drawn as a curve to the child. */
    val second: List<Pair<Int, Int>> = family.kin
        .filter { k -> family[k.child].onLine && family[k.parent].onLine && family[k.child].parent != k.parent }
        .mapNotNull { k -> index[k.parent]?.let { a -> index[k.child]?.let { b -> a to b } } }

    /** The era and y of each person down the line from Adam to Jesus. */
    val linePath: List<Pair<String?, Float>> = run {
        val jesus = people.indices.filter { (people[it].line and 2) != 0 }.maxByOrNull { wy[it] }
        generateSequence(jesus) { parent[it].takeIf { p -> p >= 0 } }.toList().reversed().map { people[it].era to wy[it] }
    }

    fun indexOf(id: Int) = index[id]
}

@Stable
private class TreeState(val model: TreeModel) {
    var scale by mutableFloatStateOf(0.5f)
    var offset by mutableStateOf(Offset.Zero)
    var view by mutableStateOf(IntSize.Zero)
    var placed = false
    var fling: Job? = null
    /** Labels drawn in the last frame, for taps. */
    val hits = ArrayList<Pair<Int, Rect>>()

    val minScale get() = if (view.width == 0) 0.02f else min(view.width / model.width, view.height / model.height) * 0.9f
    val maxScale get() = 2.2f

    fun clamp() {
        // A bad step must never lose the tree: if the zoom or position is not a number,
        // start again from Adam rather than drawing nothing.
        if (!scale.isFinite() || scale <= 0f) scale = 0.5f.coerceIn(minScale, maxScale)
        if (!offset.x.isFinite() || !offset.y.isFinite()) offset = offsetFor(0, scale)
        val w = model.width * scale
        val h = model.height * scale
        val vw = view.width.toFloat()
        val vh = view.height.toFloat()
        // The tree's edges may come only a little way in, not half a screen of blank paper.
        offset = Offset(
            if (w < vw) (vw - w) / 2 else offset.x.coerceIn(vw * 0.85f - w, vw * 0.15f),
            if (h < vh) (vh - h) / 2 else offset.y.coerceIn(vh * 0.85f - h, vh * 0.15f),
        )
    }

    fun zoomAt(factor: Float, pivot: Offset) {
        val s = (scale * factor).coerceIn(minScale, maxScale)
        offset = pivot - (pivot - offset) * (s / scale)
        scale = s
        clamp()
    }

    /** The offset that puts person [i] in the upper middle of the view at zoom [s]. */
    fun offsetFor(i: Int, s: Float) = Offset(view.width / 2f - model.wx[i] * s, view.height * 0.38f - model.wy[i] * s)

    fun jump(i: Int, s: Float) {
        scale = s.coerceIn(minScale, maxScale)
        offset = offsetFor(i, scale)
        clamp()
    }

    /** Glides to zoom [s] and [target], then makes sure someone is in view. */
    suspend fun animateTo(s: Float, target: Offset) {
        glide(s, target)
        settle()
    }

    private suspend fun glide(s: Float, target: Offset) {
        val s0 = scale
        val s1 = s.coerceIn(minScale, maxScale)
        val o0 = offset
        animate(0f, 1f, animationSpec = tween(450, easing = FastOutSlowInEasing)) { t, _ ->
            scale = s0 * (s1 / s0).pow(t)
            offset = o0 + (target - o0) * t
        }
        clamp()
    }

    /**
     * The tree is sparse away from the line to Jesus, so a drag or a fling can end on an
     * empty patch, which looks as if the tree has gone. When no one is in view, glide just
     * far enough to bring the nearest person back, a little in from the edge.
     */
    suspend fun settle() {
        val vw = view.width.toFloat()
        val vh = view.height.toFloat()
        if (vw == 0f || vh == 0f) return
        // Someone right at the edge does not count: their name would be cut off.
        val edge = min(vw, vh) * 0.06f
        // Bring them about a third of the way in, so their family around them shows too.
        val padX = vw * 0.3f
        val padY = vh * 0.25f
        var best = -1
        var bestShift = Offset.Zero
        var bestD = Float.MAX_VALUE
        for (i in 0 until model.size) {
            val sx = offset.x + model.wx[i] * scale
            val sy = offset.y + model.wy[i] * scale
            if (sx in edge..vw - edge && sy in edge..vh - edge) return
            val shift = Offset(
                when { sx < padX -> padX - sx; sx > vw - padX -> vw - padX - sx; else -> 0f },
                when { sy < padY -> padY - sy; sy > vh - padY -> vh - padY - sy; else -> 0f },
            )
            val d = shift.getDistanceSquared()
            if (d < bestD) { bestD = d; best = i; bestShift = shift }
        }
        if (best >= 0) glide(scale, offset + bestShift)
    }

    suspend fun goTo(i: Int, s: Float = max(scale, 0.9f)) = animateTo(s, offsetFor(i, s.coerceIn(minScale, maxScale)))

    /** Every generation, Adam to the last, with the line to Jesus in the middle; pan sideways from there. */
    suspend fun fit() {
        val s = (view.height / model.height).coerceIn(minScale, maxScale)
        animateTo(s, Offset(view.width / 2f - model.wx[0] * s, (view.height - model.height * s) / 2))
    }
}

/**
 * Adam and Eve's family as one big tree, top to bottom: drag to move, pinch or double-tap to
 * zoom, tap a person for who they were. [focus] is a person to start at.
 */
@Composable
fun FamilyTreeScreen(container: AppContainer, focus: Int?, onBack: () -> Unit, onPerson: (Int) -> Unit) {
    val lang = uiLanguage()
    val family by produceState<Family?>(null, lang) { value = container.family.family(lang) }
    val eras by produceState(emptyList<Era>(), lang) { value = container.repository.eras(lang).first }
    var selected by rememberSaveable { mutableStateOf(focus) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var legend by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val f = family
    val names = f?.let { rememberNames(it) }
    val density = LocalDensity.current
    val res = LocalContext.current.resources
    // Zoom and position, so coming back from someone's page finds the tree where it was left.
    val place = rememberSaveable(saver = TreePlace.Saver) { TreePlace(null) }
    val state = remember(f, names) {
        if (f == null || names == null) null else {
            val captions = { p: Person ->
                reignText(res, p) ?: p.bornAm?.takeIf { p.onLine }?.let { res.getString(R.string.family_am, it) }
            }
            TreeState(with(density) { TreeModel(f, COL.toPx(), GEN.toPx(), names, captions) })
        }
    }
    place.state = state
    BackHandler(searching) { searching = false; query = "" }

    Scaffold(
        topBar = {
            if (searching) {
                SearchField(query, { query = it }, onClose = { searching = false; query = "" })
            } else {
                CodexTopBar(
                    stringResource(R.string.family_tree_title),
                    onBack,
                    actions = {
                        IconButton(onClick = { searching = true }) {
                            Icon(Icons.Default.Search, contentDescription = stringResource(R.string.family_search))
                        }
                        IconButton(onClick = { legend = true }) {
                            Icon(Icons.Default.Info, contentDescription = stringResource(R.string.family_legend))
                        }
                    },
                )
            }
        },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        if (f == null || state == null || names == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Box(Modifier.fillMaxSize().padding(padding)) {
            TreeCanvas(f, state, eras, selected, onSelect = { selected = it })
            val sel = selected?.let { f.find(it) }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsPadding(footEdges()).padding(12.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val center = { Offset(state.view.width / 2f, state.view.height / 2f) }
                ZoomButton(rememberVectorPainter(Icons.Default.Add), stringResource(R.string.family_zoom_in)) {
                    scope.launch { val c = center(); state.animateTo(state.scale * 1.8f, c - (c - state.offset) * (min(state.scale * 1.8f, state.maxScale) / state.scale)) }
                }
                ZoomButton(painterResource(R.drawable.ic_remove), stringResource(R.string.family_zoom_out)) {
                    scope.launch { val c = center(); state.animateTo(state.scale / 1.8f, c - (c - state.offset) * (max(state.scale / 1.8f, state.minScale) / state.scale)) }
                }
                ZoomButton(painterResource(R.drawable.ic_fit), stringResource(R.string.family_fit)) { scope.launch { state.fit() } }
                if (sel != null) {
                    PersonCard(
                        sel, f, names,
                        onClose = { selected = null },
                        onOpen = { onPerson(sel.id) },
                        onGoTo = { id ->
                            selected = id
                            state.model.indexOf(id)?.let { scope.launch { state.goTo(it) } }
                        },
                    )
                }
            }
            if (searching) {
                SearchResults(f, names, query) { p ->
                    searching = false
                    query = ""
                    selected = p.id
                    state.model.indexOf(p.id)?.let { scope.launch { state.goTo(it) } }
                        ?: onPerson(p.id)
                }
            }
        }
        LaunchedEffect(state, state.view) {
            if (state.view == IntSize.Zero || state.placed) return@LaunchedEffect
            state.placed = true
            place.saved?.let { (scale, x, y) ->
                state.scale = scale
                state.offset = Offset(x, y)
                state.clamp()
                return@LaunchedEffect
            }
            val start = focus?.let { state.model.indexOf(it) }
            if (start != null) state.jump(start, 1f) else {
                // Adam at the top, the line to Jesus running down the middle.
                state.jump(0, 0.5f)
                state.offset = state.offset.copy(y = 0f)
            }
        }
    }
    if (legend) Legend(onDismiss = { legend = false })
}

/** Where the tree was left: zoom and offset, read from [state] when the screen is put away. */
private class TreePlace(val saved: List<Float>?) {
    var state: TreeState? = null

    companion object {
        val Saver = listSaver<TreePlace, Float>(
            save = { p -> p.state?.takeIf { it.placed }?.let { listOf(it.scale, it.offset.x, it.offset.y) } ?: p.saved.orEmpty() },
            restore = { TreePlace(it.takeIf { place -> place.size == 3 }) },
        )
    }
}

@Composable
private fun TreeCanvas(family: Family, state: TreeState, eras: List<Era>, selected: Int?, onSelect: (Int?) -> Unit) {
    val m = state.model
    val colors = treeColors()
    val scheme = MaterialTheme.colorScheme
    val ink = scheme.onSurface
    val muted = scheme.onSurfaceVariant
    val page = scheme.background
    val halo = page.copy(alpha = 0.82f)
    val chip = scheme.surfaceContainerHigh.copy(alpha = 0.94f)
    val rubric = Codex.colors.rubric
    val focusColor = scheme.primary
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val nameStyle = TextStyle(fontSize = 12.sp, color = ink)
    val boldStyle = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = ink)
    val captionStyle = TextStyle(fontSize = 10.sp, color = muted)
    val eraStyle = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = rubric)
    val texts = remember(m, ink) { HashMap<Int, TextLayoutResult>() }
    val eraNames = remember(eras) { eras.associate { it.key to it.name } }
    // Where each era starts down the line to Jesus. The longest run of people whose eras
    // never go back in time decides it, so one person dated out of order (Ram) is left out.
    val bands = remember(m, eras) {
        val order = eras.map { it.key }
        val seq = m.linePath.mapNotNull { (key, y) -> order.indexOf(key).takeIf { it >= 0 }?.let { it to y } }
        val len = IntArray(seq.size) { 1 }
        val prev = IntArray(seq.size) { -1 }
        for (i in seq.indices) for (j in 0 until i) {
            if (seq[j].first <= seq[i].first && len[j] + 1 > len[i]) { len[i] = len[j] + 1; prev[i] = j }
        }
        val kept = ArrayList<Pair<Int, Float>>()
        var i = len.indices.maxByOrNull { len[it] } ?: -1
        while (i >= 0) { kept += seq[i]; i = prev[i] }
        kept.reverse()
        buildList<Pair<String, Float>> {
            for ((era, y) in kept) if (lastOrNull()?.first != order[era]) add(order[era] to y - m.genPx / 2)
        }
    }
    val sel = selected?.let { m.indexOf(it) }
    // Selected person's line back to Adam.
    val ancestry = remember(sel, m) {
        val set = HashSet<Int>()
        var i = sel ?: -1
        while (i >= 0) { set += i; i = m.parent[i] }
        set
    }
    val description = stringResource(R.string.family_tree_description, m.size)
    val scope = rememberCoroutineScope()

    Canvas(
        Modifier
            .fillMaxSize()
            .background(page)
            .onSizeChanged { state.view = it; if (state.placed) state.clamp() }
            .semantics { contentDescription = description }
            .steerable()
            .zoomByWheel(state) { by, at -> state.fling?.cancel(); state.zoomAt(by, at); state.clamp() }
            .pointerInput(state) {
                val slop = viewConfiguration.touchSlop
                coroutineScope {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        state.fling?.cancel()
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
                                // When the last finger lifts there is no centroid (it is NaN):
                                // zoom only while two fingers are down and actually pinching.
                                val centroid = event.calculateCentroid(useCurrent = true)
                                if (zoom != 1f && centroid.isSpecified) state.zoomAt(zoom, centroid)
                                state.offset += pan
                                state.clamp()
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                            event.changes.firstOrNull { it.id == down.id }?.let { tracker.addPointerInputChange(it) }
                        } while (event.changes.any { it.pressed })
                        if (moving && !multi) {
                            val v = tracker.calculateVelocity()
                            val speed = sqrt(v.x * v.x + v.y * v.y)
                            if (speed > 300f) {
                                val dir = Offset(v.x / speed, v.y / speed)
                                val start = state.offset
                                state.fling = scope.launch {
                                    AnimationState(0f, speed).animateDecay(exponentialDecay()) {
                                        val want = start + dir * value
                                        state.offset = want
                                        state.clamp()
                                        // Stop at the edge of the tree instead of pressing on unseen,
                                        // and once it is barely moving, so a stop is settled at once.
                                        if ((state.offset - want).getDistance() > 1f || velocity < 40f) cancelAnimation()
                                    }
                                    state.settle()
                                }
                                return@awaitEachGesture
                            }
                        }
                        if (moving) state.fling = scope.launch { state.settle() }
                    }
                }
            }
            .pointerInput(state) {
                detectTapGestures(
                    onDoubleTap = { p -> scope.launch { state.animateTo(state.scale * 2f, p - (p - state.offset) * (min(state.scale * 2f, state.maxScale) / state.scale)) } },
                    onTap = { tap ->
                        val label = state.hits.lastOrNull { it.second.contains(tap) }?.first
                        val node = label ?: run {
                            var best = -1
                            var bestD = 26.dp.toPx()
                            for (i in 0 until m.size) {
                                val d = (Offset(state.offset.x + m.wx[i] * state.scale, state.offset.y + m.wy[i] * state.scale) - tap).getDistance()
                                if (d < bestD) { bestD = d; best = i }
                            }
                            best.takeIf { it >= 0 }
                        }
                        onSelect(node?.let { m.people[it].id })
                    },
                )
            },
    ) {
        val s = state.scale
        val o = state.offset
        val vw = size.width
        val vh = size.height
        fun x(i: Int) = o.x + m.wx[i] * s
        fun y(i: Int) = o.y + m.wy[i] * s
        val halfGen = m.genPx * s / 2
        val zoomish = s.coerceIn(0.35f, 1.2f)
        val thin = max(1.1.dp.toPx() * zoomish, 0.7f)
        val thick = 3.6.dp.toPx() * zoomish
        val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
        val dot = PathEffect.dashPathEffect(floatArrayOf(1.dp.toPx(), 4.dp.toPx()))
        fun lineColor(i: Int) = if ((m.people[i].line and 2) == 0 && (m.people[i].line and 4) != 0) colors.united else colors.line
        fun visible(x0: Float, y0: Float, x1: Float, y1: Float) = max(x0, x1) > -40 && min(x0, x1) < vw + 40 && y1 > -40 && y0 < vh + 40

        // Era bands: a hairline where each era starts down the line to Jesus.
        for ((_, top) in bands) {
            val ty = o.y + top * s
            if (ty in 0f..vh) drawLine(muted.copy(alpha = 0.25f), Offset(0f, ty), Offset(vw, ty), 1.dp.toPx())
        }

        // Parent-to-child lines: down from the parent, across, down to the child.
        fun edge(i: Int, color: Color, width: Float, cap: StrokeCap = StrokeCap.Butt) {
            val p = m.parent[i]
            val px = x(p)
            val py = y(p)
            val cx = x(i)
            val cy = y(i)
            if (!visible(px, py, cx, cy)) return
            val effect = when {
                (m.link[i] and Kin.UNCERTAIN) != 0 -> dash
                (m.link[i] and Kin.DISTANT) != 0 -> dot
                else -> null
            }
            val my = py + halfGen
            if (px == cx && effect == null) {
                drawLine(color, Offset(px, py), Offset(cx, cy), width, cap)
            } else {
                drawLine(color, Offset(px, py), Offset(px, my), width, cap)
                drawLine(color, Offset(px, my), Offset(cx, my), width, cap, effect)
                drawLine(color, Offset(cx, my), Offset(cx, cy), width, if (effect == dot) StrokeCap.Round else cap, effect)
            }
        }
        for (i in 0 until m.size) {
            val p = m.parent[i]
            if (p < 0 || (m.people[i].onLine && m.people[p].onLine)) continue
            edge(i, colors.branch(m.people[i].branch).copy(alpha = 0.7f), thin)
        }
        for (i in 0 until m.size) {
            val p = m.parent[i]
            if (p >= 0 && m.people[i].onLine && m.people[p].onLine) edge(i, lineColor(i), thick, StrokeCap.Round)
        }
        for ((a, b) in m.second) {
            val start = Offset(x(a), y(a))
            val end = Offset(x(b), y(b))
            val path = Path().apply {
                moveTo(start.x, start.y)
                cubicTo(start.x + 3 * halfGen, start.y, end.x + 3 * halfGen, end.y, end.x, end.y)
            }
            drawPath(path, colors.united, style = Stroke(thick * 0.6f, pathEffect = dash))
        }
        if (ancestry.size > 1) for (i in ancestry) if (m.parent[i] >= 0) edge(i, focusColor, thick * 0.9f, StrokeCap.Round)

        // People: men round, women rings, peoples and clans square; a crown over kings and queens.
        val r = 4.dp.toPx() * s.coerceIn(0.4f, 1.15f)
        for (i in 0 until m.size) {
            val cx = x(i)
            val cy = y(i)
            if (cx < -20 || cx > vw + 20 || cy < -20 || cy > vh + 20) continue
            val p = m.people[i]
            val color = if (p.onLine) lineColor(i) else colors.branch(p.branch)
            val rr = if (p.onLine) r * 1.4f else r
            val c = Offset(cx, cy)
            when (p.sex) {
                'f' -> {
                    drawCircle(page, rr, c)
                    drawCircle(color, rr * 0.8f, c, style = Stroke(rr * 0.45f))
                }
                'g' -> drawRect(color, Offset(cx - rr, cy - rr), Size(2 * rr, 2 * rr))
                else -> drawCircle(color, rr, c)
            }
            if (p.king && s > 0.25f) crown(colors.kingdom(p.kingdom), c, rr)
            if (i == sel) drawCircle(focusColor, rr + 5.dp.toPx(), c, style = Stroke(2.5.dp.toPx()))
        }

        // Names, most important first, leaving out any that would cover another.
        state.hits.clear()
        val grid = HashMap<Long, ArrayList<Rect>>()
        val cell = 64.dp.toPx()
        fun cells(rect: Rect) = sequence {
            for (gx in (rect.left / cell).toInt()..(rect.right / cell).toInt()) {
                for (gy in (rect.top / cell).toInt()..(rect.bottom / cell).toInt()) yield(gx.toLong() shl 32 or (gy.toLong() and 0xffffffffL))
            }
        }
        fun free(rect: Rect) = cells(rect).none { k -> grid[k]?.any { it.overlaps(rect) } == true }
        fun take(rect: Rect) = cells(rect).forEach { k -> grid.getOrPut(k) { ArrayList() } += rect }
        val gap = 4.dp.toPx()
        val lineH = 16.dp.toPx()
        val showCaptions = s >= 0.7f
        val estimate = 6.4.dp.toPx()
        var shown = 0
        val order = if (sel != null) sequenceOf(sel) + m.order.asSequence().filter { it != sel } else m.order.asSequence()
        for (i in order) {
            if (shown >= 260) break
            val nx = x(i)
            val ny = y(i)
            if (nx < -160 || nx > vw || ny < -lineH || ny > vh + lineH) continue
            val p = m.people[i]
            val left = nx + r * 1.4f + gap
            val name = m.label[i]
            val must = i == sel
            if (!must && !free(Rect(left, ny - lineH / 2, left + name.length * estimate, ny + lineH / 2))) continue
            val bold = p.onLine || must
            val text = texts.getOrPut(i * 2 + if (bold) 1 else 0) {
                measurer.measure(name, if (bold) boldStyle else nameStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val caption = if (showCaptions) m.caption[i]?.let { c -> texts.getOrPut(-1 - i) { measurer.measure(c, captionStyle, maxLines = 1) } } else null
            val w = max(text.size.width, caption?.size?.width ?: 0)
            val top = ny - text.size.height / 2f
            val rect = Rect(left - 2.dp.toPx(), top - 1.dp.toPx(), left + w + 2.dp.toPx(), top + text.size.height + (caption?.size?.height ?: 0) + 1.dp.toPx())
            if (!must && !free(rect)) continue
            take(rect)
            shown++
            drawRoundRect(halo, rect.topLeft, rect.size, CornerRadius(3.dp.toPx()))
            drawText(text, color = if (must) focusColor else if (p.onLine) lineColor(i) else ink, topLeft = Offset(left, top))
            caption?.let { drawText(it, topLeft = Offset(left, top + text.size.height)) }
            state.hits += i to rect
        }

        // Era names stay on the left edge while their part of the tree is on screen; one that
        // would overlap the one above is left out.
        var lastBottom = Float.NEGATIVE_INFINITY
        for ((n, era) in bands.withIndex()) {
            val name = eraNames[era.first] ?: continue
            val top = o.y + era.second * s
            val bottom = bands.getOrNull(n + 1)?.let { o.y + it.second * s } ?: (o.y + m.height * s)
            if (bottom < 0 || top > vh) continue
            val t = texts.getOrPut(-100_000 - n) { measurer.measure(name, eraStyle, maxLines = 1) }
            val pad = Offset(6.dp.toPx(), 3.dp.toPx())
            val h = t.size.height + 2 * pad.y
            val ly = (top + 6.dp.toPx()).coerceAtLeast(6.dp.toPx()).coerceAtMost(bottom - h - 6.dp.toPx())
            if (ly + h < 0 || ly < lastBottom + 2.dp.toPx()) continue
            lastBottom = ly + h
            val box = Rect(Offset(6.dp.toPx(), ly), Size(t.size.width + 2 * pad.x, h))
            drawRoundRect(chip, box.topLeft, box.size, CornerRadius(h / 2))
            drawText(t, topLeft = box.topLeft + pad)
        }
    }
}

/** A small crown above a king or queen, in their kingdom's colour. */
private fun DrawScope.crown(color: Color, at: Offset, r: Float) {
    val w = r * 1.5f
    val base = at.y - r - r * 0.5f
    val h = r * 1.2f
    val path = Path().apply {
        moveTo(at.x - w, base)
        lineTo(at.x - w, base - h)
        lineTo(at.x - w / 2, base - h * 0.45f)
        lineTo(at.x, base - h * 1.15f)
        lineTo(at.x + w / 2, base - h * 0.45f)
        lineTo(at.x + w, base - h)
        lineTo(at.x + w, base)
        close()
    }
    drawPath(path, color)
}

@Composable
private fun ZoomButton(icon: Painter, label: String, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(44.dp), shape = CircleShape) {
        Icon(icon, contentDescription = label)
    }
}

/** The tapped person: who they were, with a way to their page and up to their parent. */
@Composable
private fun PersonCard(p: Person, family: Family, names: PersonNames, onClose: () -> Unit, onOpen: () -> Unit, onGoTo: (Int) -> Unit) {
    Surface(
        Modifier.fillMaxWidth().widthIn(max = 480.dp).padding(top = 4.dp),
        shape = Codex.leaf,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
    ) {
        Column(Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(top = 8.dp)) {
                    Text(names[p], style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (names[p] != p.englishName && !p.unnamed) {
                        Text(p.englishName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.family_close)) }
            }
            Text(
                personSummary(p),
                Modifier.padding(top = 2.dp, end = 12.dp),
                style = MaterialTheme.typography.labelMedium,
                color = Codex.colors.rubric,
            )
            p.brief?.let {
                Text(it, Modifier.padding(top = 4.dp, end = 12.dp), style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Row(Modifier.padding(top = 10.dp, end = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(stringResource(R.string.family_details), onOpen, emphasized = true)
                val parent = p.parent?.let { family.find(it) }
                if (parent != null) Pill("↑ " + names[parent], { onGoTo(parent.id) }, Modifier.weight(1f, fill = false))
            }
        }
    }
}

/** "Generation 33 · King of Judah · 715–686 BC". */
@Composable
fun personSummary(p: Person): String = buildList {
    if (p.placed) add(stringResource(R.string.family_generation, p.generation))
    p.role?.let { roleText(it) }?.let { add(it) }
    p.kingdom?.let { add(kingdomText(it)) }
    reignText(p)?.let { add(it) }
    p.lived?.let { add(stringResource(R.string.family_lived_short, it)) }
}.joinToString(" · ")

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).windowInsetsPadding(barEdges()).heightIn(min = 64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        TextField(
            query,
            onQuery,
            Modifier.weight(1f).focusRequester(focus),
            placeholder = { Text(stringResource(R.string.family_search_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {}),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
            ),
        )
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQuery("") }) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.family_clear)) }
        }
    }
}

@Composable
fun SearchResults(family: Family, names: PersonNames, query: String, onPick: (Person) -> Unit) {
    val results = remember(family, query) { family.search(query) }
    if (query.isBlank()) return
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainerLow, shadowElevation = 4.dp) {
        if (results.isEmpty()) {
            Text(stringResource(R.string.family_no_results), Modifier.padding(Codex.space.l), color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@Surface
        }
        LazyColumn(Modifier.heightIn(max = 420.dp)) {
            items(results, key = { it.id }) { p ->
                Column(Modifier.fillMaxWidth().clickable { onPick(p) }.padding(horizontal = Codex.space.l, vertical = 10.dp)) {
                    Text(names[p], style = MaterialTheme.typography.titleSmall)
                    Text(
                        listOfNotNull(p.englishName.takeIf { it != names[p] }, personSummary(p).ifBlank { null }).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    p.brief?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            }
        }
    }
}

/** What the colours, shapes and lines mean. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend(onDismiss: () -> Unit) {
    val c = treeColors()
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.family_close)) } },
        title = { Text(stringResource(R.string.family_legend)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LegendRow(c.line, stringResource(R.string.family_legend_line), thick = true)
                LegendRow(c.united, stringResource(R.string.family_legend_luke), thick = true)
                LegendRow(c.beforeFlood, branchText(0))
                LegendRow(c.shem, branchText(1))
                LegendRow(c.ham, branchText(2))
                LegendRow(c.japheth, branchText(3))
                LegendRow(MaterialTheme.colorScheme.onSurfaceVariant, stringResource(R.string.family_legend_uncertain), effect = 1)
                LegendRow(MaterialTheme.colorScheme.onSurfaceVariant, stringResource(R.string.family_legend_distant), effect = 2)
                Text(stringResource(R.string.family_legend_shapes), style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for ((k, color) in listOf('u' to c.united, 'j' to c.judah, 'i' to c.israel, 'h' to c.herods)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Canvas(Modifier.size(16.dp)) { crown(color, Offset(size.width / 2, size.height), size.width / 3) }
                            Text(kingdomText(k), Modifier.padding(start = 4.dp), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Text(stringResource(R.string.family_legend_source), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}

@Composable
private fun LegendRow(color: Color, label: String, thick: Boolean = false, effect: Int = 0) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.width(32.dp).size(32.dp, 12.dp)) {
            val pe = when (effect) {
                1 -> PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
                2 -> PathEffect.dashPathEffect(floatArrayOf(1.dp.toPx(), 4.dp.toPx()))
                else -> null
            }
            drawLine(color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), (if (thick) 4 else 2).dp.toPx(),
                if (effect == 2) StrokeCap.Round else StrokeCap.Butt, pe)
        }
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

