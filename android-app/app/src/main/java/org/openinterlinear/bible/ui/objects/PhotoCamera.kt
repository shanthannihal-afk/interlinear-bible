package org.openinterlinear.bible.ui.objects

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** How a photo of [width] x [height] lies on the screen: [zoom] 1 shows all of it; [x], [y] is how far its middle is moved. */
@Stable
class PhotoCamera(private val width: Int, private val height: Int) {
    var zoom by mutableFloatStateOf(1f)
        private set
    var x by mutableFloatStateOf(0f)
        private set
    var y by mutableFloatStateOf(0f)
        private set
    private var view = IntSize.Zero
    private var motion: Job? = null

    fun room(size: IntSize) {
        view = size
        clamp()
    }

    fun stop() {
        motion?.cancel()
        motion = null
    }

    /** Moves by [pan] and grows by [factor] around [at], a place on the screen. */
    fun move(pan: Offset, factor: Float = 1f, at: Offset = Offset(view.width / 2f, view.height / 2f)) {
        if (!pan.isFinite() || !factor.isFinite() || !at.isSpecified || !at.isFinite()) return
        val next = (zoom * factor).coerceIn(1f, MOST)
        val f = next / zoom
        val dx = at.x - view.width / 2f
        val dy = at.y - view.height / 2f
        x = dx - (dx - x) * f + pan.x
        y = dy - (dy - y) * f + pan.y
        zoom = next
        clamp()
    }

    fun fling(scope: CoroutineScope, vx: Float, vy: Float) {
        if (!vx.isFinite() || !vy.isFinite()) return
        stop()
        motion = scope.launch {
            var last = 0f
            // One run for both directions: along the line of the finger.
            AnimationState(0f, 1f).animateDecay(exponentialDecay(1.6f, 0.002f)) {
                val d = value - last
                last = value
                move(Offset(vx * d, vy * d))
            }
        }
    }

    /** Nearer to [at], or back to the whole photo. */
    fun toggle(scope: CoroutineScope, at: Offset) {
        stop()
        val to = if (zoom > 1.2f) 1f else 3f
        motion = scope.launch { animate(zoom, to, animationSpec = tween(280)) { v, _ -> move(Offset.Zero, v / zoom, at) } }
    }

    private fun clamp() {
        if (view.width == 0 || view.height == 0) return
        val fit = min(view.width / width.toFloat(), view.height / height.toFloat())
        val overX = max(0f, (width * fit * zoom - view.width) / 2)
        val overY = max(0f, (height * fit * zoom - view.height) / 2)
        x = x.coerceIn(-overX, overX)
        y = y.coerceIn(-overY, overY)
    }

    private fun Offset.isFinite() = x.isFinite() && y.isFinite()

    private companion object {
        const val MOST = 8f
    }
}

fun Modifier.moveByHand(photo: PhotoCamera, scope: CoroutineScope) = pointerInput(photo) {
    var lastTap = 0L
    var lastPlace = Offset.Zero
    awaitEachGesture {
        val first = awaitFirstDown(requireUnconsumed = false)
        photo.stop()
        val speed = VelocityTracker().apply { addPointerInputChange(first) }
        var fingers = 1
        var way = Offset.Zero
        var dragging = false
        do {
            val event = awaitPointerEvent()
            val down = event.changes.count { it.pressed }
            fingers = max(fingers, down)
            val pan = event.calculatePan()
            way += pan
            if (down == 1) speed.addPointerInputChange(event.changes.first { it.pressed })
            if (fingers > 1 || way.getDistance() > viewConfiguration.touchSlop) dragging = true
            if (dragging && down > 0) photo.move(pan, event.calculateZoom(), event.calculateCentroid(useCurrent = false).let { if (it.isSpecified) it else first.position })
            event.changes.forEach { if (it.positionChanged()) it.consume() }
        } while (event.changes.any { it.pressed })
        if (dragging) {
            if (fingers == 1) speed.calculateVelocity().let { photo.fling(scope, it.x, it.y) }
        } else {
            val now = first.uptimeMillis
            if (now - lastTap < viewConfiguration.doubleTapTimeoutMillis && (first.position - lastPlace).getDistance() < 48.dp.toPx()) {
                photo.toggle(scope, first.position)
                lastTap = 0
            } else lastTap = now
            lastPlace = first.position
        }
    }
}
