package org.openinterlinear.bible.ui.map

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.openinterlinear.bible.data.MapBox
import org.openinterlinear.bible.data.MapFrame

/**
 * What part of the map is on the screen: the map point in the middle ([x], [y]) and how many
 * pixels a degree of longitude takes ([scale]). [density] is the screen's pixels per dp.
 */
@Stable
class MapCamera(private val density: Float) {
    var x by mutableFloatStateOf(35.2f)
    var y by mutableFloatStateOf(-34f)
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
    private var motion: Job? = null

    /** The whole world fits in the width; at most, a village and its fields. */
    val minScale get() = if (view.width == 0) density else view.width / WORLD.width
    val maxScale get() = 420f * density

    /** How far in the map is, in dp per degree: 1 is the whole world on a phone, 100 the land of Israel. */
    val zoom get() = scale / density

    private val midX get() = (view.width + side) / 2f
    private val midY get() = (view.height - covered + above) / 2f
    /** The height that nothing covers. */
    private val openHeight get() = (view.height - covered - above).toFloat()

    fun screen(mx: Float, my: Float) = Offset((mx - x) * scale + midX, (my - y) * scale + midY)
    fun screenX(mx: Float) = (mx - x) * scale + midX
    fun screenY(my: Float) = (my - y) * scale + midY

    /** The part of the map on the screen. */
    val visible get() = MapBox(x - midX / scale, y - midY / scale, x + (view.width - midX) / scale, y + (view.height - midY) / scale)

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
        if (!x.isFinite() || !y.isFinite()) { x = 35.2f; y = -34f }
        scale = scale.coerceIn(minScale, maxScale)
        val halfW = (view.width - side) / 2f / scale
        x = if (2 * halfW >= WORLD.width) WORLD.centerX else x.coerceIn(WORLD.left + halfW, WORLD.right - halfW)
        // The map fills the screen up to the top edge, behind the buttons as well.
        val up = midY / scale
        val down = (view.height - covered - midY) / scale
        y = if (up + down >= WORLD.height) WORLD.centerY else y.coerceIn(WORLD.top + up, WORLD.bottom - down)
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
        if (placed) {
            x += (midX - beforeX) / scale
            y += (midY - before) / scale
            clamp()
        }
    }

    fun panBy(d: Offset) {
        x -= d.x / scale
        y -= d.y / scale
        clamp()
    }

    /** Zooms, keeping the map point under [at] where it is. */
    fun zoomBy(factor: Float, at: Offset) {
        val mx = x + (at.x - midX) / scale
        val my = y + (at.y - midY) / scale
        scale = (scale * factor).coerceIn(minScale, maxScale)
        x = mx - (at.x - midX) / scale
        y = my - (at.y - midY) / scale
        clamp()
    }

    fun dp(pixels: Float) = pixels / density

    /** The zoom at which [box] fills the open part of the view, with a margin. */
    private fun scaleFor(box: MapBox): Float {
        val margin = 28 * density
        val w = max(view.width - side - 2 * margin, 1f)
        val h = max(openHeight - 2 * margin, 1f)
        return min(w / max(box.width, 0.01f), h / max(box.height, 0.01f)).coerceIn(minScale, maxScale)
    }

    fun show(box: MapBox) {
        motion?.cancel()
        scale = scaleFor(box)
        x = box.centerX
        y = box.centerY
        clamp()
    }

    /** Whether the reader has zoomed well out from [home] to a view that also takes in [other]. */
    fun zoomedOutFrom(home: MapBox, other: MapBox) = scale < scaleFor(home) / 1.5f && other.inside(visible)

    fun flyTo(scope: CoroutineScope, box: MapBox) = flyTo(scope, scaleFor(box), box.centerX, box.centerY)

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
        val w = max(open - left - right, 1f)
        val h = max(openHeight - top - bottom, 1f)
        val goal = min(w / max(box.width, 0.01f), h / max(box.height, 0.01f)).coerceIn(minScale, FOLLOW_ZOOM * density)
        val a = screen(box.left, box.top)
        val z = screen(box.right, box.bottom)
        val seen = a.x >= side + left && z.x <= view.width - right && a.y >= above + top && z.y <= view.height - covered - bottom
        if (seen && scale in goal * 0.5f..goal * 1.5f) return scale
        flyTo(scope, goal, box.centerX + (right - left) / 2 / goal, box.centerY - (top - bottom) / 2 / goal, 900)
        return goal
    }

    fun flyTo(scope: CoroutineScope, toScale: Float, toX: Float, toY: Float, millis: Int = 600) {
        move(scope) {
            val s0 = scale; val x0 = x; val y0 = y
            val s1 = toScale.coerceIn(minScale, maxScale)
            animate(0f, 1f, animationSpec = tween(millis, easing = FastOutSlowInEasing)) { t, _ ->
                scale = s0 * (s1 / s0).pow(t)
                // Move so that the zoom runs straight at its goal instead of swinging past it.
                val part = if (abs(s1 / s0 - 1f) < 0.01f) t else (1 / scale - 1 / s0) / (1 / s1 - 1 / s0)
                x = x0 + (toX - x0) * part
                y = y0 + (toY - y0) * part
            }
            clamp()
        }
    }

    fun zoomTo(scope: CoroutineScope, factor: Float, at: Offset = Offset(midX, midY)) {
        val s1 = (scale * factor).coerceIn(minScale, maxScale)
        val mx = x + (at.x - midX) / scale
        val my = y + (at.y - midY) / scale
        flyTo(scope, s1, mx - (at.x - midX) / s1, my - (at.y - midY) / s1)
    }

    /** Moves the map just enough to bring a point out from under the card or the edge. */
    fun reveal(scope: CoroutineScope, mx: Float, my: Float) {
        val p = screen(mx, my)
        val pad = 48 * density
        val open = view.height - covered.toFloat()
        val dx = p.x - p.x.coerceIn(min(side + pad, midX), max(view.width - pad, midX))
        val dy = p.y - p.y.coerceIn(min(above + pad, midY), max(open - pad, midY))
        if (dx != 0f || dy != 0f) flyTo(scope, scale, x + dx / scale, y + dy / scale)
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

    fun stop() { motion?.cancel() }

    private fun move(scope: CoroutineScope, block: suspend () -> Unit) {
        motion?.cancel()
        motion = scope.launch { block() }
    }

    private companion object {
        val WORLD = MapBox.WORLD
        /** The closest a journey is followed (dp per degree), so there is always some country around it. */
        const val FOLLOW_ZOOM = 200f
    }
}
