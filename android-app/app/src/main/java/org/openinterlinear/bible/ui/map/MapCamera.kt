package org.openinterlinear.bible.ui.map

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.openinterlinear.bible.data.MapBox
import org.openinterlinear.bible.data.MapFrame
import org.openinterlinear.bible.data.Relief

/**
 * What part of the map is on the screen: the map point in the middle ([x], [y]) and how many
 * pixels a degree of longitude takes there ([scale]). [density] is the screen's pixels per dp.
 * With [globe], the map becomes the round earth far out; without, it stays a flat map.
 */
@Stable
class MapCamera(private val density: Float, private val globe: Boolean = true) {
    var x by mutableFloatStateOf(35.2f)
    var y by mutableFloatStateOf(HOME_Y)
    var scale by mutableFloatStateOf(10f * density)
    var view by mutableStateOf(IntSize.Zero)
    /** Height at the bottom that a card covers; [x], [y] is the middle of the rest. */
    var covered by mutableIntStateOf(0)
        private set
    /** Height at the top that the clock and the buttons cover. */
    var above by mutableIntStateOf(0)
        private set
    /** Width at the left that a card covers, when the map has to be seen beside it. */
    private var side by mutableIntStateOf(0)
    /** Whether the reader has moved the map since it last began to follow a journey. */
    var free by mutableStateOf(false)
    /** Whether the map has been put where it should start; until then there is nothing to show. */
    var placed by mutableStateOf(false)
    /** The heights of the land, once they are read. */
    var relief by mutableStateOf<Relief?>(null)
    /** How far the map leans back to show its hills: 0 is flat, 1 as far as it goes. */
    var lean by mutableFloatStateOf(0f)
    /** Whether it leans or is about to, so that what is brought into view fits then. */
    var leans = false
    /** The direction at the top of the screen, in degrees clockwise from north. */
    var bearing by mutableFloatStateOf(0f)
    private var motion: Job? = null
    /** How the map will be seen where it is flying to, so that it can be drawn on the way. */
    var ahead: MapSight? = null
        private set

    /** The whole earth fits on the screen; at most, a village and its fields, or in Jerusalem a pool and its steps. */
    val minScale get() = smallest(y)
    val maxScale get() = largest(x, y)
    private fun largest(x: Float, y: Float) = density * (CLOSEST + (CITY - CLOSEST) * (relief?.detail(x, y) ?: 0f))

    private fun smallest(y: Float) = when {
        view.width == 0 -> density
        globe -> min(view.width - side, max(view.height - covered - above, view.height / 3)) * GLOBE * MapSight.RAD * MapSight.slim(y)
        else -> view.width / WORLD.width
    }

    /**
     * How far in the map is, in dp per degree: about 3 is the whole globe on a phone, 100 the land of Israel.
     * The globe is the same size wherever it is turned, so it is measured as at Jerusalem.
     */
    val zoom get() = if (globe) scale / density / MapSight.slim(y) * MapSight.slim(HOME_Y) else scale / density

    private val midX get() = (view.width + side) / 2f
    private val midY get() = (view.height - covered + above) / 2f
    /** The height that nothing covers. */
    private val openHeight get() = (view.height - covered - above).toFloat()

    /** How the map is seen just now. */
    val sight: MapSight by derivedStateOf { sight(lean, x, y, scale) }

    private fun sight(lean: Float, x: Float, y: Float, scale: Float): MapSight {
        val zoom = scale / density
        // The globe turns into level land once its edge is out of sight, and only then leans back.
        val edge = if (view.width == 0) 9f else MapSight.filling(view.width / density, view.height / density) * MapSight.RAD * MapSight.slim(HOME_Y)
        val level = (zoom / edge - 1) / 0.5f
        val round = if (globe) 1 - MapSight.smooth(level) else 0f
        val angle = if (globe) lean * LEAN * level.coerceIn(0f, 1f) else 0f
        return MapSight(x, y, scale, angle, bearing * MapSight.RAD, round, midX, midY, view.width.toFloat(), max(view.height, 1).toFloat(), density, relief)
    }

    fun screen(mx: Float, my: Float) = sight.screen(mx, my)

    /** The map point under a point of the screen; beside the globe, the middle of the map. */
    fun map(at: Offset) = sight.map(at) ?: Offset(x, y)

    /** The part of the map on the screen. */
    val visible get() = sight.visible

    /** The part of the map in the open, where a name has room: not under the card or right at the edge. */
    val open: MapBox get() {
        val w = max((view.width - side) / 2f - 40 * density, 1f) / scale
        val h = max(openHeight / 2 - 12 * density, 1f) / scale
        return MapBox(x - w, y - h, x + w, y + h)
    }

    /** What is on the screen now, as a picture reaching this much further on every side. */
    fun frame(marginX: Float = 0f, marginY: Float = 0f) =
        MapFrame(x, y, scale, midX + marginX, midY + marginY, view.width + 2 * marginX, view.height + 2 * marginY)

    fun clamp() {
        // A bad step must never lose the map: without a usable position, start again at Jerusalem.
        if (!scale.isFinite() || scale <= 0f) scale = 10f * density
        if (!x.isFinite() || !y.isFinite()) { x = 35.2f; y = HOME_Y }
        if (!bearing.isFinite()) bearing = 0f
        y = y.coerceIn(-180f, 180f)
        scale = scale.coerceIn(minScale, maxScale)
        val up = midY / scale
        val down = (view.height - covered - midY) / scale
        if (globe) {
            // The earth goes on round and round, but its poles stay up and down.
            x = sight.turn(x)
            val round = sight.round
            val before = y
            y = if (up + down >= WORLD.height) y.coerceIn(-POLE, POLE)
            else y.coerceIn(max(WORLD.top + up * (1 - round), -POLE), min(WORLD.bottom - down * (1 - round), POLE))
            if (y != before) resize(before, round)
            return
        }
        val halfW = (view.width - side) / 2f / scale
        x = if (2 * halfW >= WORLD.width) WORLD.centerX else x.coerceIn(WORLD.left + halfW, WORLD.right - halfW)
        // The map fills the screen up to the top edge, behind the buttons as well.
        y = if (up + down >= WORLD.height) WORLD.centerY else y.coerceIn(WORLD.top + up, WORLD.bottom - down)
    }

    /** A globe stays as large as it was when it is turned north or south from [before]. */
    private fun resize(before: Float, round: Float) {
        scale = (scale * (1 + (MapSight.slim(y) / MapSight.slim(before) - 1) * round)).coerceIn(minScale, maxScale)
    }

    /**
     * A card of this height now covers the bottom of the map, or one of this width its [left],
     * and the buttons this much of its [top]. The map itself does not move.
     */
    fun cover(height: Int = covered, left: Int = side, top: Int = above) {
        if (height == covered && left == side && top == above) return
        val beforeX = midX
        val before = midY
        covered = height
        side = left
        above = top
        // The globe moves along to the middle of what is left.
        if (placed) panBy(Offset(beforeX - midX, before - midY) * (1 - sight.round))
    }

    /** What a step across the screen is on the map, near its middle, in pixels east and south. */
    private fun ground(d: Offset, c: Float = sight.c): Offset {
        val b = bearing * MapSight.RAD
        // On the leaning map a finger crosses more land upwards than sideways.
        val down = d.y / c
        return Offset(d.x * cos(b) - down * sin(b), d.x * sin(b) + down * cos(b))
    }

    fun panBy(d: Offset) {
        val g = ground(d)
        val before = y
        x -= g.x / scale
        y = (y - g.y / scale).coerceIn(-180f, 180f)
        if (globe && y != before) resize(before, sight.round)
        clamp()
    }

    /** Zooms, keeping the map point under [at] where it is. */
    fun zoomBy(factor: Float, at: Offset) {
        val held = sight.map(at)
        scale = (scale * factor).coerceIn(minScale, maxScale)
        clamp()
        if (held != null) hold(held, at)
    }

    /** Turns the map by [degrees] clockwise around what is under [at]. */
    fun turnBy(degrees: Float, at: Offset) {
        val held = sight.map(at)
        bearing = sight.turn(bearing - degrees)
        if (held != null) hold(held, at)
    }

    /** Leans the map back by a part of how far it can, or lays it flatter. */
    fun leanBy(part: Float) { lean = (lean + part).coerceIn(0f, 1f) }

    /** After two fingers: a map that is all but upright is put quite upright. */
    fun settle(scope: CoroutineScope) { if (bearing != 0f && abs(bearing) < 7f) northUp(scope) }

    /** Brings the map point [m] back under [at]; on the globe not in one step. */
    private fun hold(m: Offset, at: Offset) {
        repeat(if (sight.round > 0f || sight.c < 1f) 3 else 1) {
            if (sight.round == 1f && sight.front(m.x, m.y) < 0.5f) return
            val p = sight.screen(m.x, m.y)
            panBy(at - p)
        }
    }

    fun dp(pixels: Float) = pixels / density

    /** The zoom at which [box] fills the open part of the view, with a margin. */
    private fun scaleFor(box: MapBox): Float {
        val margin = 28 * density
        val w = max(view.width - side - 2 * margin, 1f)
        val h = max(openHeight - 2 * margin, 1f)
        return min(w / max(box.width, 0.01f), h / max(box.height, 0.01f)).coerceIn(minScale, maxScale)
    }

    /** Where the camera has to be. */
    private class Spot(val scale: Float, val x: Float, val y: Float)

    /**
     * From where [box] fills the open part of the view but for these margins (pixels). On the leaning map what is near
     * looks larger and what is far smaller, so the place is found by trying.
     */
    private fun spotFor(box: MapBox, left: Float, right: Float, top: Float, bottom: Float, closest: Float): Spot {
        val w = max(view.width - side - left - right, 1f)
        val h = max(openHeight - top - bottom, 1f)
        val s = min(w / max(box.width, 0.01f), h / max(box.height, 0.01f)).coerceIn(smallest(box.centerY), closest)
        var spot = Spot(s, box.centerX + (right - left) / 2 / s, box.centerY - (top - bottom) / 2 / s)
        if (!globe) return spot
        repeat(8) {
            val t = sight(if (leans) 1f else 0f, spot.x, spot.y, spot.scale)
            var x0 = Float.MAX_VALUE; var y0 = Float.MAX_VALUE; var x1 = -Float.MAX_VALUE; var y1 = -Float.MAX_VALUE
            for (i in 0..4) for (j in 0..4) {
                val p = t.screen(box.left + box.width * i / 4, box.top + box.height * j / 4)
                x0 = min(x0, p.x); x1 = max(x1, p.x); y0 = min(y0, p.y); y1 = max(y1, p.y)
            }
            val k = min(w / max(x1 - x0, 1f), h / max(y1 - y0, 1f)).coerceIn(0.6f, 1.5f)
            val d = ground(Offset((x0 + x1) / 2 - (side + left + w / 2), (y0 + y1) / 2 - (above + top + h / 2)), t.c) / spot.scale
            val ny = (spot.y + d.y).coerceIn(-POLE, POLE)
            spot = Spot((spot.scale * k).coerceIn(smallest(ny), closest), spot.x + d.x, ny)
        }
        return spot
    }

    /** The whole of [box] in the open, with a margin. */
    private fun spotFor(box: MapBox) = (28 * density).let { spotFor(box, it, it, it, it, maxScale) }

    fun show(box: MapBox) {
        motion?.cancel()
        val to = spotFor(box)
        scale = to.scale
        x = to.x
        y = to.y
        clamp()
    }

    /** Whether the reader has zoomed well out from [home] to a view that also takes in [other]. */
    fun zoomedOutFrom(home: MapBox, other: MapBox) = scale < scaleFor(home) / 1.5f && other.inside(visible)

    fun flyTo(scope: CoroutineScope, box: MapBox) = spotFor(box).let { flyTo(scope, it.scale, it.x, it.y) }

    /**
     * Brings [box], a journey or the next part of one, into view with room around it, clear of the
     * buttons at the right, unless it is there already or the reader has moved the map elsewhere.
     * Returns the zoom it will be seen at.
     */
    fun follow(scope: CoroutineScope, box: MapBox): Float {
        if (free) return scale
        val open = view.width - side
        val left = min(44 * density, open * 0.15f)
        val right = min(68 * density, open * 0.25f)
        val top = min(60 * density, openHeight * 0.25f) // the traveller stands above the way
        val bottom = min(40 * density, openHeight * 0.15f)
        val goal = spotFor(box, left, right, top, bottom, FOLLOW_ZOOM * density)
        val corners = listOf(screen(box.left, box.top), screen(box.right, box.top), screen(box.left, box.bottom), screen(box.right, box.bottom))
        val seen = corners.all { it.x >= side + left && it.x <= view.width - right && it.y >= above + top && it.y <= view.height - covered - bottom }
        if (seen && scale in goal.scale * 0.5f..goal.scale * 1.5f) return scale
        flyTo(scope, goal.scale, goal.x, goal.y, 900)
        return goal.scale
    }

    /** Flies to a view: straight there if it is near, and out and in again if it is far away, so that the way can be seen. */
    fun flyTo(scope: CoroutineScope, toScale: Float, toX: Float, toY: Float, millis: Int = 600) {
        val x0 = x; val y0 = y
        val y1 = toY.coerceIn(-POLE, POLE)
        val dx = if (globe) sight.turn(toX - x0) else toX - x0
        val dy = y1 - y0
        // Measured as at Jerusalem, so that the size of the globe does not change with where it is turned.
        fun even(scale: Float, y: Float) = if (globe) scale / MapSight.slim(y) * MapSight.slim(HOME_Y) else scale
        fun uneven(e: Float, y: Float) = if (globe) e * MapSight.slim(y) / MapSight.slim(HOME_Y) else e
        val e0 = ln(even(scale, y0))
        val e1 = ln(even(toScale.coerceIn(smallest(y1), max(smallest(y1), largest(toX, y1))), y1))
        val way = hypot(dx, dy)
        // From up here the whole way fits on the screen.
        val high = ln(max(1.1f * view.width / max(way, 0.001f), even(smallest(y0), y0)))
        val dip = max(0f, min(e0, e1) - high)
        fun size(t: Float) = e0 + (e1 - e0) * t - dip * 4 * t * (1 - t)
        // The farther out, the faster it goes over the land, so that it seems to go evenly.
        val steps = 48
        val gone = FloatArray(steps + 1)
        for (i in 1..steps) gone[i] = gone[i - 1] + exp(-size((i - 0.5f) / steps))
        move(scope) {
            ahead = sight(if (leans) 1f else lean, toX, y1, uneven(exp(e1), y1))
            animate(0f, 1f, animationSpec = tween((millis + 420 * dip).toInt().coerceAtMost(2800), easing = FastOutSlowInEasing)) { t, _ ->
                val i = (t * steps).toInt().coerceIn(0, steps - 1)
                val part = (gone[i] + (gone[i + 1] - gone[i]) * (t * steps - i)) / gone[steps]
                x = x0 + dx * part
                y = y0 + dy * part
                scale = uneven(exp(size(t)), y).coerceIn(minScale, max(maxScale, scale))
            }
            ahead = null
            clamp()
        }
    }

    /** Out until the whole earth is there, the Bible's lands in front. */
    fun wholeEarth(scope: CoroutineScope) = flyTo(scope, 0f, 35.2f, HOME_Y, 1100)

    /** Zooms by [factor] towards what is under [at]. */
    fun zoomTo(scope: CoroutineScope, factor: Float, at: Offset = Offset(midX, midY)) = move(scope) {
        var done = 0f
        animate(0f, 1f, animationSpec = tween(420, easing = FastOutSlowInEasing)) { t, _ ->
            zoomBy(factor.pow(t - done), at)
            done = t
        }
    }

    /** Turns north to the top again. */
    fun northUp(scope: CoroutineScope) = move(scope) {
        val from = bearing
        animate(from, 0f, animationSpec = tween(400, easing = FastOutSlowInEasing)) { v, _ -> bearing = v }
    }

    /** Brings a place into the middle of what is open, no farther out than [atLeast] (dp per degree). */
    fun focus(scope: CoroutineScope, mx: Float, my: Float, atLeast: Float) = flyTo(scope, max(scale, atLeast * density), mx, my, 800)

    /** The view as it is, to come back to with [back]. */
    fun here() = floatArrayOf(scale, x, y)
    fun back(scope: CoroutineScope, to: FloatArray) = flyTo(scope, to[0], to[1], to[2], 700)

    /** Moves the map just enough to bring a point out from under the card or the edge. */
    fun reveal(scope: CoroutineScope, mx: Float, my: Float) {
        if (sight.front(mx, my) < 0.5f) return flyTo(scope, scale, mx, my)
        val p = screen(mx, my)
        val pad = 48 * density
        val open = view.height - covered.toFloat()
        val dx = p.x - p.x.coerceIn(min(side + pad, midX), max(view.width - pad, midX))
        val dy = p.y - p.y.coerceIn(min(above + pad, midY), max(open - pad, midY))
        if (dx != 0f || dy != 0f) ground(Offset(dx, dy)).let { flyTo(scope, scale, x + it.x / scale, y + it.y / scale) }
    }

    /** Lets the map run on after a quick drag, until it slows down or reaches the edge of the world. */
    fun fling(scope: CoroutineScope, velocity: Offset) {
        val speed = velocity.getDistance()
        if (!speed.isFinite() || speed < 300f) return
        val dir = velocity / speed
        move(scope) {
            var done = 0f
            AnimationState(0f, speed).animateDecay(exponentialDecay()) {
                val (x0, y0) = x to y
                panBy(dir * (value - done))
                done = value
                if ((x == x0 && y == y0 && value > 1f) || this.velocity < 30f) cancelAnimation()
            }
        }
    }

    fun stop() { motion?.cancel(); ahead = null }

    private fun move(scope: CoroutineScope, block: suspend () -> Unit) {
        motion?.cancel()
        ahead = null
        motion = scope.launch { block() }
    }

    private companion object {
        val WORLD = MapBox.WORLD
        /** The closest one can go anywhere, and in Jerusalem (dp per degree); a kilometre is then about 18 and 80 dp. */
        const val CLOSEST = 2000f
        const val CITY = 9000f
        /** The closest a journey is followed (dp per degree), so there is always some country around it. */
        const val FOLLOW_ZOOM = 200f
        /** How far the map leans back (radians), about 48 degrees. */
        const val LEAN = 0.84f
        /** The globe's radius when it is smallest, as a part of the room there is. */
        const val GLOBE = 0.45f
        /** The map height of 80 degrees: the middle of the map comes no nearer to the poles. */
        const val POLE = 139.6f
        /** Jerusalem's. */
        const val HOME_Y = -33.6f
    }
}
