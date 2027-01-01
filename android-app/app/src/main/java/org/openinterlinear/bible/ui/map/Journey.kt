package org.openinterlinear.bible.ui.map

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.openinterlinear.bible.OwnTexts
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.AtlasPlace
import org.openinterlinear.bible.data.AtlasRoute
import org.openinterlinear.bible.data.MapFrame
import org.openinterlinear.bible.data.WayHeights
import org.openinterlinear.bible.ui.guide.RefChips
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.FloatingCard

/** A place on a journey, and at which of its stops the traveller is there: some are visited twice. */
class JourneyMark(val name: String, val place: AtlasPlace?, val x: Float, val y: Float, val steps: List<Int>)

/**
 * Travels along a journey: from stop to stop, waiting at each until its story can be read,
 * with the map following. The reader may stop, go on, or step back at any time.
 */
@Stable
class JourneyPlayer(val route: AtlasRoute, private val camera: MapCamera, startAt: Int = WHOLE) {
    private val steps = route.steps
    private val last = steps.lastIndex

    /** The stop that is told about, where the traveller is or is on the way to; [WHOLE] while the whole journey is shown. */
    var step by mutableIntStateOf(startAt.coerceIn(WHOLE, last))
        private set
    /** How far along the way the traveller is. */
    var at by mutableFloatStateOf(steps.getOrNull(startAt)?.at ?: 0f)
        private set
    var playing by mutableStateOf(false)
        private set
    /** Whether the traveller is on the move just now. */
    var moving by mutableStateOf(false)
        private set
    /** Whether the card tells each stop's story, which then needs time to be read. */
    var telling = true
    /** Which way the traveller last faced. */
    var west = false

    /** Where the traveller is on the map. */
    val x get() = route.way.x(at)
    val y get() = route.way.y(at)

    val started get() = step >= 0
    val finished by derivedStateOf { step == last && at >= steps[last].at }
    val hasNext get() = step < last

    /** How much of the journey is done, from stop to stop: 1.5 is halfway from the second to the third. */
    val done: Float get() {
        if (step <= 0) return 0f
        val from = steps[step - 1].at
        return step - 1 + ((at - from) / (steps[step].at - from)).coerceIn(0f, 1f)
    }

    val marks: List<JourneyMark> = steps.withIndex().groupBy { (_, s) -> s.x to s.y }.map { (_, visits) ->
        val s = visits.first().value
        JourneyMark(s.name, s.place, s.x, s.y, visits.map { it.index })
    }
    val places = marks.mapNotNullTo(HashSet()) { it.place?.key }

    private var job: Job? = null

    /** Goes on from here to the end, or once more from the start. */
    fun play(scope: CoroutineScope) = run(scope) {
        playing = true
        if (finished) step = WHOLE
        if (!started) read(begin(scope)) else if (at < steps[step].at) read(travel(scope, step))
        onwards(scope)
    }

    fun pause() {
        job?.cancel()
        playing = false
        moving = false
    }

    /** On to the next stop at once; keeps playing if it was. */
    fun next(scope: CoroutineScope) {
        if (!hasNext) return
        run(scope) {
            if (!started) read(begin(scope)) else travel(scope, step + 1).let { if (playing && hasNext) read(it) }
            if (playing) onwards(scope)
        }
    }

    /** Back to the stop before, and from the first to the whole journey. */
    fun back(scope: CoroutineScope) = if (step <= 0) whole(scope) else goTo(scope, step - 1, keepPlaying = true)

    /** Straight to a stop. */
    fun goTo(scope: CoroutineScope, to: Int, keepPlaying: Boolean = false) {
        if (!keepPlaying) playing = false
        run(scope) {
            step = to
            at = steps[to].at
            find(scope)
            if (playing) { read(0); onwards(scope) }
        }
    }

    /** Brings the traveller back into view, and the map along with them again. */
    fun find(scope: CoroutineScope) {
        camera.free = false
        follow(scope, steps[(step - 1).coerceAtLeast(0)].at, steps[if (step == 0) 1 else step].at)
    }

    /** Shows the whole journey at once. */
    fun whole(scope: CoroutineScope) {
        pause()
        step = WHOLE
        at = 0f
        camera.free = false
        camera.follow(scope, route.way.line.box)
    }

    private fun run(scope: CoroutineScope, block: suspend () -> Unit) {
        job?.cancel()
        moving = false
        // From here on the map follows again, wherever the reader has moved it.
        camera.free = false
        job = scope.launch { block() }
    }

    private suspend fun onwards(scope: CoroutineScope) {
        while (hasNext) {
            val spent = travel(scope, step + 1)
            if (hasNext) read(spent)
        }
        playing = false
    }

    private fun begin(scope: CoroutineScope): Long {
        step = 0
        at = 0f
        follow(scope, 0f, steps[1].at)
        return 0
    }

    private fun follow(scope: CoroutineScope, from: Float, to: Float) = camera.follow(scope, route.way.part(from, to).box)

    /** Travels to a stop from wherever the traveller is; returns how long that took (ms). */
    private suspend fun travel(scope: CoroutineScope, to: Int): Long {
        val from = at
        val goal = steps[to].at
        step = to
        val scale = follow(scope, from, goal)
        delay(HEAD_START)
        val time = (camera.dp((goal - from) * scale) * MS_PER_DP).toInt().coerceIn(1500, 5500)
        moving = true
        animate(from, goal, animationSpec = tween(time, easing = PACE)) { v, _ -> at = v }
        at = goal
        moving = false
        return HEAD_START + time
    }

    /** Waits until the text of this stop can have been read, [spent] ms of which have gone by. The card may be opened meanwhile. */
    private suspend fun read(spent: Long) {
        val story = (1500L + 55L * steps[step].text.length - spent).coerceAtLeast(PASSING)
        var waited = 0L
        while (waited < if (telling) story else PASSING) {
            delay(100)
            waited += 100
        }
    }

    companion object {
        const val WHOLE = -1
        private const val HEAD_START = 450L
        private const val MS_PER_DP = 11f
        /** How long the traveller stays at a stop whose story is not shown (ms). */
        private const val PASSING = 1600L
        private val PACE = CubicBezierEasing(0.35f, 0f, 0.45f, 1f)

        fun saver(route: AtlasRoute, camera: MapCamera) = Saver<JourneyPlayer, Int>(save = { it.step }, restore = { JourneyPlayer(route, camera, it) })
    }
}

/**
 * The journey as a whole, or the stop the traveller is at. It is one line, so the map has the
 * room; [open] adds what happened there, where it is, and its verses. A drag up or down does the same.
 */
@Composable
internal fun JourneyCard(player: JourneyPlayer, climb: WayHeights?, lang: String, scope: CoroutineScope, maxText: Dp, open: Boolean, onOpen: (Boolean) -> Unit, onOpenVerse: (Int) -> Unit) {
    val route = player.route
    val step = route.steps.getOrNull(player.step)
    val numbers = NumberFormat.getIntegerInstance(OwnTexts.numbers(lang))
    @Composable fun about(km: Int) = km.takeIf { it > 0 }?.let { stringResource(R.string.atlas_about_km, numbers.format(it)) }
    val sea = step != null && player.step > 0 && route.way.mostlySea(route.steps[player.step - 1].at, step.at)
    SideEffect { player.telling = open }
    FloatingCard {
        Column(
            Modifier
                .pointerInput(Unit) {
                    var moved = 0f
                    detectVerticalDragGestures(onDragStart = { moved = 0f }, onDragEnd = { if (abs(moved) > 24.dp.toPx()) onOpen(moved < 0) }) { _, d -> moved += d }
                }
                .padding(start = 6.dp, end = 2.dp, bottom = 6.dp),
        ) {
            // With large text the name needs the width: the open card gives it a line of its own,
            // and the closed one leaves out the buttons from stop to stop.
            val large = LocalDensity.current.fontScale >= LARGE_TEXT
            val toggle = stringResource(if (open) R.string.atlas_less else R.string.atlas_more)
            val name: @Composable (Modifier) -> Unit = { modifier ->
                Column(modifier.clickable(onClickLabel = toggle) { onOpen(!open) }.padding(horizontal = 10.dp)) {
                    val label = if (step == null) listOfNotNull(stringResource(R.string.atlas_stops, numbers.format(route.steps.size)), about(route.km))
                    else listOfNotNull("${numbers.format(player.step + 1)} / ${numbers.format(route.steps.size)}", about(step.km))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(label.joinToString(" · "), Modifier.weight(1f, fill = false), style = MaterialTheme.typography.labelMedium, color = Codex.colors.rubric,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (step != null && step.km > 0) Icon(
                            painterResource(if (sea) R.drawable.ic_ship else R.drawable.ic_walk),
                            contentDescription = stringResource(if (sea) R.string.atlas_by_sea else R.string.atlas_by_land),
                            Modifier.size(14.dp), tint = Codex.colors.rubric,
                        )
                    }
                    Text(
                        step?.name ?: stringResource(R.string.atlas_travel),
                        // A screen reader tells the story even where only the name is seen.
                        if (step == null) Modifier else Modifier.semantics { liveRegion = LiveRegionMode.Polite; contentDescription = "${step.name}. ${step.text}" },
                        style = MaterialTheme.typography.titleMedium, maxLines = if (open) 3 else 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (large && open) name(Modifier.fillMaxWidth().padding(top = 8.dp))
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledIconButton(onClick = { if (player.playing) player.pause() else player.play(scope) }, Modifier.size(48.dp)) {
                    when {
                        player.playing -> Icon(painterResource(R.drawable.ic_pause), contentDescription = stringResource(R.string.atlas_pause))
                        player.finished -> Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.atlas_travel_again))
                        else -> Icon(Icons.Default.PlayArrow, contentDescription = stringResource(R.string.atlas_travel))
                    }
                }
                if (large && open) Spacer(Modifier.weight(1f)) else name(Modifier.weight(1f))
                if (!large || open) {
                    IconButton(onClick = { player.back(scope) }, Modifier.size(40.dp, 48.dp), enabled = player.started) {
                        Icon(painterResource(R.drawable.ic_previous), contentDescription = stringResource(R.string.atlas_previous_stop))
                    }
                    IconButton(onClick = { player.next(scope) }, Modifier.size(40.dp, 48.dp), enabled = player.hasNext) {
                        Icon(painterResource(R.drawable.ic_next), contentDescription = stringResource(R.string.atlas_next_stop))
                    }
                }
                IconButton(onClick = { onOpen(!open) }, Modifier.size(40.dp, 48.dp)) {
                    Icon(
                        if (open) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                        contentDescription = toggle, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Progress(player, Modifier.padding(start = 12.dp, top = 4.dp, end = 14.dp))
            // Each stop starts at the top of its text. Where room is short the text gives way, never the buttons.
            if (open) key(player.step) {
                Column(
                    Modifier.weight(1f, fill = false).heightIn(max = maxText).verticalScroll(rememberScrollState())
                        .padding(start = 12.dp, top = 6.dp, end = 14.dp, bottom = 4.dp),
                ) {
                    if (step == null) {
                        route.about?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        climb?.let { Climb(player, it, numbers) }
                        Text(stringResource(R.string.atlas_way_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        return@Column
                    }
                    Text(step.text, style = MaterialTheme.typography.bodyMedium, minLines = 2)
                    step.place?.let {
                        Text(stringResource(R.string.atlas_today, it.todayIn(lang)), Modifier.padding(top = 4.dp),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    climb?.let { Climb(player, it, numbers) }
                    RefChips(step.refs, onOpenVerse)
                }
            }
        }
    }
}

/** How high the way goes and what that asks of a walker: of the whole journey, or since the stop before. */
@Composable
private fun Climb(player: JourneyPlayer, climb: WayHeights, numbers: NumberFormat) {
    // Rounded: the line on the map is only about where people went.
    @Composable fun text(id: Int, vararg metres: Int) = stringResource(id, *metres.map { numbers.format((it / 50f).roundToInt() * 50) }.toTypedArray())
    val step = climb.steps.getOrNull(player.step)
    val lines = if (player.step == JourneyPlayer.WHOLE) listOfNotNull(
        text(R.string.way_highest, climb.heights.max()),
        text(R.string.way_all, climb.up, climb.down).takeIf { climb.up + climb.down >= 300 && player.route.km > 0 },
        (climb.land / 30f).roundToInt().takeIf { it > 1 && player.route.km > 0 }?.let { stringResource(R.string.way_days, numbers.format(it)) },
    ) else if (step == null || player.route.steps[player.step].km == 0) emptyList() else listOfNotNull(
        when {
            step.up >= 100 && step.down >= 100 -> text(R.string.way_up_down, step.up, step.down)
            step.up >= 100 -> text(R.string.way_up, step.up)
            step.down >= 100 -> text(R.string.way_down, step.down)
            else -> null
        },
    )
    val color = mapColors().route(player.route)
    val land = Codex.colors.rule
    val label = stringResource(R.string.way_profile)
    val marked = player.route.steps
    Canvas(Modifier.padding(top = 8.dp).fillMaxWidth().height(44.dp).semantics { contentDescription = label }) {
        val h = climb.heights
        val low = min(0, h.min()).toFloat()
        val high = max(h.max(), 400).toFloat()
        fun y(m: Float) = size.height - 2.dp.toPx() - (m - low) / (high - low) * (size.height - 8.dp.toPx())
        fun x(part: Float) = part * size.width
        fun at(part: Float): Float {
            val i = (part * (h.size - 1)).coerceIn(0f, h.size - 1.001f)
            return h[i.toInt()] + (h[i.toInt() + 1] - h[i.toInt()]) * (i - i.toInt())
        }
        val line = Path().apply { for (i in h.indices) if (i == 0) moveTo(0f, y(h[0].toFloat())) else lineTo(x(i / (h.size - 1f)), y(h[i].toFloat())) }
        val under = Path().apply { addPath(line); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
        drawPath(under, land, alpha = 0.55f)
        val done = player.at / player.route.way.length
        clipRect(right = x(done)) { drawPath(under, color, alpha = 0.3f) }
        // The level of the sea, where the way goes below it.
        if (low < -50f) drawLine(color, Offset(0f, y(0f)), Offset(size.width, y(0f)), 1.dp.toPx(), alpha = 0.35f)
        drawPath(line, color, style = Stroke(1.6.dp.toPx(), join = StrokeJoin.Round))
        for (s in marked) (s.at / player.route.way.length).let { drawCircle(color, 2.2.dp.toPx(), Offset(x(it), y(at(it)))) }
        if (player.started) drawCircle(color, 5.dp.toPx(), Offset(x(done).coerceIn(5.dp.toPx(), size.width - 5.dp.toPx()), y(at(done))))
    }
    for (l in lines) Text(l, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** From this text size on, the map's cards and buttons give names the room of what can be left out. */
internal const val LARGE_TEXT = 1.5f

/** The stops as points on a line, filled as far as the traveller has come. */
@Composable
private fun Progress(player: JourneyPlayer, modifier: Modifier) {
    val color = mapColors().route(player.route)
    val rest = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier.fillMaxWidth().height(8.dp)) {
        val r = 3.dp.toPx()
        val y = size.height / 2
        val gap = (size.width - 2 * r) / player.route.steps.lastIndex
        val done = player.done
        drawLine(rest, Offset(r, y), Offset(size.width - r, y), 2.dp.toPx())
        drawLine(color, Offset(r, y), Offset(r + gap * done, y), 2.dp.toPx())
        for (i in player.route.steps.indices) drawCircle(if (i <= done + 0.001f) color else rest, if (i == player.step) r * 1.33f else r, Offset(r + gap * i, y))
    }
}

/** The traveller, on a pin over the place: walking by land, in a ship by sea, facing the way they go. */
internal fun DrawScope.traveller(player: JourneyPlayer, cam: MapCamera, colors: MapColors, walker: Painter, ship: Painter) {
    val way = player.route.way
    val at = player.at
    val foot = cam.screen(way.x(at), way.y(at))
    // Which way it goes on the whole, not at every bend.
    val near = 16.dp.toPx() / cam.scale
    val across = (way.x((at + near).coerceAtMost(way.length)) - way.x((at - near).coerceAtLeast(0f))) * cam.scale
    if (abs(across) > 8.dp.toPx()) player.west = across < 0
    val sea = if (player.moving) way.bySea(at) else way.bySea((at - near).coerceAtLeast(0f))
    val stride = if (player.moving) sin(at * cam.scale / 5.dp.toPx()) else 0f
    val r = 15.dp.toPx()
    val middle = Offset(foot.x, foot.y - 25.dp.toPx() - if (sea) 0f else abs(stride) * 1.8.dp.toPx())
    val color = colors.route(player.route)
    val pin = Path().apply {
        moveTo(foot.x, foot.y)
        lineTo(middle.x - r * 0.6f, middle.y + r * 0.78f)
        lineTo(middle.x + r * 0.6f, middle.y + r * 0.78f)
        close()
    }
    val edge = 2.6.dp.toPx()
    drawPath(pin, colors.land, style = Stroke(edge * 2, join = StrokeJoin.Round, cap = StrokeCap.Round))
    drawCircle(colors.land, r + edge, middle)
    drawPath(pin, color)
    drawCircle(color, r, middle)
    val side = 21.dp.toPx()
    withTransform({
        if (player.west) scale(-1f, 1f, middle)
        if (sea) rotate(stride * 5f, middle)
        translate(middle.x - side / 2, middle.y - side / 2)
    }) {
        with(if (sea) ship else walker) { draw(Size(side, side), colorFilter = ColorFilter.tint(if (colors.dark) Color(0xFF1C1B1F) else Color.White)) }
    }
}
