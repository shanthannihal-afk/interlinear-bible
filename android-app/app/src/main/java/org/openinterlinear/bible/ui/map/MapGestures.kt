package org.openinterlinear.bible.ui.map

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.ln
import kotlinx.coroutines.CoroutineScope

/** What two fingers are doing: nothing yet, moving the map between them, or leaning it. */
private enum class Two { NOTHING, MOVING, LEANING }

/**
 * The gestures people know from other maps. One finger moves the map or spins the globe; a double tap zooms in, and
 * held and drawn up or down it zooms smoothly; two fingers zoom, turn and move it, lean it when both go up or down
 * together, and zoom out with one tap. [leaned] is told when the reader has leaned the map by hand.
 */
internal fun Modifier.mapGestures(camera: MapCamera, scope: CoroutineScope, leaned: () -> Unit, tapped: (Offset) -> Unit) = pointerInput(camera) {
    awaitEachGesture {
        val first = awaitFirstDown(requireUnconsumed = false)
        camera.stop()
        val end = touches(camera, scope, first, leaned) ?: return@awaitEachGesture
        // A tap; a second one soon after and near it makes it a double tap.
        val second = withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) {
            var d = awaitFirstDown(requireUnconsumed = false)
            while (d.uptimeMillis - end.uptimeMillis < viewConfiguration.doubleTapMinTimeMillis) d = awaitFirstDown(requireUnconsumed = false)
            d
        }
        if (second == null || (second.position - first.position).getDistance() > 48.dp.toPx()) return@awaitEachGesture tapped(first.position)
        second.consume()
        drawZoom(camera, scope, second)
    }
}

/** Follows the fingers until all are lifted; returns the end of it if it was only a tap of one finger. */
private suspend fun AwaitPointerEventScope.touches(camera: MapCamera, scope: CoroutineScope, first: PointerInputChange, leaned: () -> Unit): PointerInputChange? {
    val slop = viewConfiguration.touchSlop
    val tracker = VelocityTracker().apply { addPointerInputChange(first) }
    var moving = false
    var two = Two.NOTHING
    var many = false
    var travel = Offset.Zero
    var spread = 1f
    var turned = 0f
    var turning = false
    var lean = false
    var last = first
    do {
        val event = awaitPointerEvent()
        val down = event.changes.count { it.pressed }
        if (down >= 2) many = true
        if (many) {
            if (down >= 2) {
                val zoom = event.calculateZoom()
                val turn = event.calculateRotation()
                val pan = event.calculatePan()
                val centroid = event.calculateCentroid(useCurrent = true)
                if (two == Two.NOTHING) {
                    travel += pan
                    spread *= zoom
                    turned += turn
                    val apart = abs(ln(spread)) * event.calculateSize()
                    // Side by side and both up or down: that leans the map.
                    if (abs(travel.y) > slop && abs(travel.y) > 2 * abs(travel.x) && apart < slop && abs(turned) < 8 && event.level()) two = Two.LEANING
                    else if (apart > slop || abs(turned) > 10 || travel.getDistance() > slop * 1.6f) two = Two.MOVING
                }
                if (two == Two.LEANING) {
                    camera.leanBy(-pan.y / 180.dp.toPx())
                    lean = true
                } else if (two == Two.MOVING) {
                    camera.free = true
                    if (!turning) {
                        turned += turn
                        if (abs(turned) > 14) turning = true
                    }
                    // Pictures of a pinch without a middle (NaN) must never reach the map.
                    if (centroid.isSpecified) {
                        if (zoom != 1f) camera.zoomBy(zoom, centroid)
                        if (turning && turn != 0f) camera.turnBy(turn, centroid)
                    }
                    camera.panBy(pan)
                }
            }
            event.changes.forEach { if (it.positionChanged()) it.consume() }
        } else {
            val pan = event.calculatePan()
            if (!moving) {
                travel += pan
                if (travel.getDistance() > slop) moving = true
            }
            if (moving) {
                camera.free = true
                camera.panBy(pan)
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
        }
        event.changes.firstOrNull { it.id == first.id }?.let { tracker.addPointerInputChange(it); last = it }
    } while (event.changes.any { it.pressed })
    val time = last.uptimeMillis - first.uptimeMillis
    when {
        lean -> leaned()
        many && two == Two.NOTHING -> if (time < 400) { camera.free = true; camera.zoomTo(scope, 0.5f) }
        many -> camera.settle(scope)
        moving -> tracker.calculateVelocity().let { camera.fling(scope, Offset(it.x, it.y)) }
        // A flick so quick that only its two ends were seen is not a tap either.
        time < viewConfiguration.longPressTimeoutMillis && (last.position - first.position).getDistance() <= slop -> return last
    }
    return null
}

/** The second tap of a double tap: lifted at once, the map comes nearer; drawn down it comes nearer too, and up it goes away. */
private suspend fun AwaitPointerEventScope.drawZoom(camera: MapCamera, scope: CoroutineScope, down: PointerInputChange) {
    var drawn = 0f
    var moving = false
    do {
        val event = awaitPointerEvent()
        val c = event.changes.firstOrNull { it.id == down.id } ?: break
        val dy = c.position.y - c.previousPosition.y
        drawn += dy
        if (abs(drawn) > viewConfiguration.touchSlop) moving = true
        if (moving && dy != 0f) {
            camera.free = true
            camera.zoomBy(exp(dy / 130.dp.toPx()), down.position)
        }
        event.changes.forEach { it.consume() }
    } while (event.changes.any { it.pressed })
    if (!moving) { camera.free = true; camera.zoomTo(scope, 2f, down.position) }
}

/** How far the fingers are from their middle. */
private fun PointerEvent.calculateSize(): Float {
    val middle = calculateCentroid(useCurrent = true)
    if (!middle.isSpecified) return 0f
    val on = changes.filter { it.pressed }
    return on.sumOf { (it.position - middle).getDistance().toDouble() }.toFloat() / on.size
}

/** Whether two fingers are more beside than above each other. */
private fun PointerEvent.level(): Boolean {
    val (a, b) = changes.filter { it.pressed }.take(2).map { it.position }
    val angle = abs(Math.toDegrees(atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())))
    return angle < 40 || angle > 140
}
