package org.openinterlinear.bible.ui.map

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.AtlasPlace
import org.openinterlinear.bible.data.AtlasRoute
import org.openinterlinear.bible.data.MapFrame
import org.openinterlinear.bible.ui.theme.Codex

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

    /** Waits until the text of this stop can have been read, [spent] ms of which have gone by. */
    private suspend fun read(spent: Long) = delay((1500L + 55L * steps[step].text.length - spent).coerceAtLeast(1600L))

    companion object {
        const val WHOLE = -1
        private const val HEAD_START = 450L
        private const val MS_PER_DP = 11f
        private val PACE = CubicBezierEasing(0.35f, 0f, 0.45f, 1f)

        fun saver(route: AtlasRoute, camera: MapCamera) = Saver<JourneyPlayer, Int>(save = { it.step }, restore = { JourneyPlayer(route, camera, it) })
    }
}

/** The journey as a whole, or the stop the traveller is at: what happened there, where it is, and the way on. */
@Composable
internal fun JourneyCard(player: JourneyPlayer, lang: String, scope: CoroutineScope, maxText: Dp, onClose: () -> Unit, onOpenVerse: (Int) -> Unit) {
    val route = player.route
    val step = route.steps.getOrNull(player.step)
    val numbers = NumberFormat.getIntegerInstance(Locale.forLanguageTag(lang))
    @Composable fun about(km: Int) = km.takeIf { it > 0 }?.let { stringResource(R.string.atlas_about_km, numbers.format(it)) }
    MapCard {
        Column(Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 8.dp)) {
            if (step == null) {
                CardTitle(route.name, listOfNotNull(stringResource(R.string.atlas_stops, numbers.format(route.steps.size)), about(route.km)).joinToString(" · "), onClose)
                Text(
                    stringResource(R.string.atlas_way_note),
                    Modifier.weight(1f, fill = false).padding(top = 4.dp, end = 12.dp).heightIn(max = maxText).verticalScroll(rememberScrollState()),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = { player.play(scope) }, Modifier.padding(top = 10.dp, bottom = 4.dp)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, Modifier.size(20.dp))
                    Text(stringResource(R.string.atlas_travel), Modifier.padding(start = 8.dp))
                }
                return@Column
            }
            CardTitle(step.name, "${numbers.format(player.step + 1)} / ${numbers.format(route.steps.size)} · ${route.name}", onClose, labelLines = 1)
            // Each stop starts at the top of its text. Where room is short the text gives way, never the buttons.
            key(player.step) {
                Column(Modifier.weight(1f, fill = false).heightIn(max = maxText).verticalScroll(rememberScrollState()).padding(end = 12.dp)) {
                    Text(
                        step.text,
                        Modifier.padding(top = 2.dp).semantics { liveRegion = LiveRegionMode.Polite; contentDescription = "${step.name}. ${step.text}" },
                        style = MaterialTheme.typography.bodyMedium, minLines = 2,
                    )
                    val way = about(step.km)
                    val today = step.place?.let { stringResource(R.string.atlas_today, it.todayIn(lang)) }
                    if (way != null || today != null) Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (way != null) {
                            val sea = route.way.mostlySea(route.steps[player.step - 1].at, step.at)
                            Icon(
                                painterResource(if (sea) R.drawable.ic_ship else R.drawable.ic_walk),
                                contentDescription = stringResource(if (sea) R.string.atlas_by_sea else R.string.atlas_by_land),
                                Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(listOfNotNull(way, today).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Progress(player, Modifier.padding(top = 10.dp, end = 12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { player.back(scope) }) {
                    Icon(painterResource(R.drawable.ic_previous), contentDescription = stringResource(R.string.atlas_previous_stop))
                }
                FilledIconButton(onClick = { if (player.playing) player.pause() else player.play(scope) }, Modifier.size(48.dp)) {
                    when {
                        player.playing -> Icon(painterResource(R.drawable.ic_pause), contentDescription = stringResource(R.string.atlas_pause))
                        player.finished -> Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.atlas_travel_again))
                        else -> Icon(Icons.Default.PlayArrow, contentDescription = stringResource(R.string.atlas_travel))
                    }
                }
                IconButton(onClick = { player.next(scope) }, enabled = player.hasNext) {
                    Icon(painterResource(R.drawable.ic_next), contentDescription = stringResource(R.string.atlas_next_stop))
                }
                Row(
                    Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (r in step.refs) AssistChip(onClick = { onOpenVerse(r.verseId) }, label = { Text(r.label, maxLines = 1) })
                }
            }
        }
    }
}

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

/** A journey: solid by land, dashed by sea, with arrows at even distances. */
internal fun DrawScope.route(r: AtlasRoute, cam: MapFrame, painter: MapPainter, colors: MapColors, alpha: Float) {
    val color = colors.route(r)
    if (alpha > 0.3f) painter.lines(this, listOf(r.way.line), cam, colors.land, 5f, 0.7f * alpha)
    for (s in r.way.stretches) painter.lines(this, listOf(s.line), cam, color, 2.4f, alpha, dashed = s.sea)
    val h = 5.4.dp.toPx()
    val gap = 76.dp.toPx() / cam.scale
    // A short way still has one arrow.
    var d = if (r.way.length < gap) r.way.length / 2 else gap / 2
    while (d < r.way.length) {
        val m = Offset(cam.screenX(r.way.x(d)), cam.screenY(r.way.y(d)))
        if (m.x > -h && m.y > -h && m.x < cam.width + h && m.y < cam.height + h) {
            val angle = atan2(r.way.dy(d), r.way.dx(d))
            fun corner(turn: Float) = Offset(m.x + cos(angle + turn) * h, m.y + sin(angle + turn) * h)
            drawPath(Path().apply {
                corner(0f).let { moveTo(it.x, it.y) }
                corner(2.45f).let { lineTo(it.x, it.y) }
                corner(-2.45f).let { lineTo(it.x, it.y) }
                close()
            }, color, alpha)
        }
        d += gap
    }
}

/** The part of the way that the traveller has behind them. */
internal fun DrawScope.travelled(player: JourneyPlayer, cam: MapFrame, painter: MapPainter, colors: MapColors) {
    val way = player.route.way
    val at = player.at
    if (at <= 0f) return
    val done = way.stretches.filter { it.from < at }
    fun line(s: org.openinterlinear.bible.data.Way.Stretch) = listOf(if (s.to <= at) s.line else way.part(s.from, at))
    for (s in done) painter.lines(this, line(s), cam, colors.land, 6.4f, 0.8f)
    for (s in done) painter.lines(this, line(s), cam, colors.route(player.route), 3.6f, dashed = s.sea)
}

/** The traveller, on a pin over the place: walking by land, in a ship by sea, facing the way they go. */
internal fun DrawScope.traveller(player: JourneyPlayer, cam: MapFrame, colors: MapColors, walker: Painter, ship: Painter) {
    val way = player.route.way
    val at = player.at
    val foot = Offset(cam.screenX(way.x(at)), cam.screenY(way.y(at)))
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
