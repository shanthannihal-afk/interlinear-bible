@file:OptIn(ExperimentalFoundationApi::class)

package org.openinterlinear.bible.ui.theme

import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.onFocusedBoundsChanged
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import org.openinterlinear.bible.R

/*
 * A remote control or a keyboard: the app draws a ring round what is chosen, the arrows also
 * scroll through long texts in which there is nothing to choose, and on a map, the family tree,
 * an object or a photo OK lets the arrows move it as a finger would.
 */

/** How much of the window one press may scroll, so that no text is jumped over. */
private const val STEP = 0.6f

/** What stays free round the chosen thing: the top bar covers the top of a page. */
private val UNDER_BAR = 104.dp
private val ABOVE_FOOT = 48.dp

/** Scrolls to the chosen thing, but at most [STEP] of the window for each press of a key. */
private class Steps(private val under: Float, private val above: Float) : BringIntoViewSpec {
    /** What is left of the way when this step ends; not known until its first moment. */
    private var rest = Float.NaN
    var byKey = false

    fun next() {
        rest = Float.NaN
    }

    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val start = min(under, containerSize * 0.22f)
        val end = containerSize - min(above, containerSize * 0.1f)
        val way = when {
            offset >= start && offset + size <= end -> 0f
            size > end - start -> if (offset > start) offset - start else if (offset + size < end) offset + size - end else 0f
            offset < start -> offset - start
            else -> offset + size - end
        }
        if (!byKey || way == 0f) return way
        val step = containerSize * STEP
        if (rest.isNaN()) rest = if (way > 0) max(0f, way - step) else min(0f, way + step)
        return if (way > 0) max(0f, way - rest) else min(0f, way - rest)
    }
}

/** Everything the app shows, for people who use it with keys as well. */
@Composable
fun WithKeys(content: @Composable BoxScope.() -> Unit) {
    val view = LocalView.current
    val focus = LocalFocusManager.current
    val density = LocalDensity.current
    val keys = LocalInputModeManager.current.inputMode == InputMode.Keyboard
    val steps = remember(density) { with(density) { Steps(UNDER_BAR.toPx(), ABOVE_FOOT.toPx()) } }
    steps.byKey = keys
    var root by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var chosen by remember { mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy()) }
    fun place(clip: Boolean): Rect? {
        val r = root?.takeIf { it.isAttached } ?: return null
        val c = chosen?.takeIf { it.isAttached } ?: return null
        return r.localBoundingBoxOf(c, clip)
    }
    /** Scrolls down (or up) towards the chosen thing if it is out of sight; false if it is in sight. */
    fun towards(down: Boolean): Boolean {
        if (onCanvas) return false
        val at = place(clip = false) ?: return false
        val low = view.height - with(density) { 4.dp.toPx() }
        val high = with(density) { UNDER_BAR.toPx() } * 0.75f
        val far = if (down) at.bottom - low else high - at.top
        if (far <= 1f) return false
        view.wheel(if (down) far + 24 else -far - 24)
        return true
    }
    val ring = MaterialTheme.colorScheme.primary
    val gap = MaterialTheme.colorScheme.background
    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { root = it }
            .onFocusedBoundsChanged { chosen = it }
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                steps.next()
                when (e.key) {
                    Key.DirectionDown -> towards(true)
                    Key.DirectionUp -> towards(false)
                    else -> false
                }
            }
            .onKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                val to = when (e.key) {
                    Key.DirectionDown -> FocusDirection.Down
                    Key.DirectionUp -> FocusDirection.Up
                    Key.DirectionLeft -> FocusDirection.Left
                    Key.DirectionRight -> FocusDirection.Right
                    else -> return@onKeyEvent false
                }
                // Where there is nothing more that way: to the map that lies under the buttons, or on through the page.
                if (!focus.moveFocus(to)) {
                    val under = canvas
                    if (under != null) under.requestFocus()
                    else if (to == FocusDirection.Down) view.wheel(view.height * STEP)
                    else if (to == FocusDirection.Up) view.wheel(-view.height * STEP)
                }
                true
            }
            .drawWithContent {
                drawContent()
                val at = (if (keys) place(clip = true) else null)?.takeIf { it.width > 0 && it.height > 0 } ?: return@drawWithContent
                val wide = 3.dp.toPx()
                // Inside the window's edge where the thing itself reaches it.
                val out = 2.dp.toPx()
                val left = max(at.left - out, wide)
                val top = max(at.top - out, wide)
                val size = Size(min(at.right + out, this.size.width - wide) - left, min(at.bottom + out, this.size.height - wide) - top)
                val round = CornerRadius(min(size.minDimension / 2, 14.dp.toPx()))
                drawRoundRect(gap, Offset(left, top), size, round, Stroke(wide * 2))
                drawRoundRect(ring, Offset(left, top), size, round, Stroke(wide))
            },
    ) { CompositionLocalProvider(LocalBringIntoViewSpec provides steps) { content() } }
}

/** The map or object that fills the page, if there is one. Being under everything else, the arrows alone never find it. */
private var canvas: FocusRequester? = null
private var onCanvas = false

/** A turn of the wheel that [WithKeys] makes is meant for the page, not for a map. */
private var ownWheel = false

/** Scrolls what lies in the middle of the window by [by] pixels, as the wheel of a mouse does. */
private fun View.wheel(by: Float) {
    val notch = ViewConfiguration.get(context).scaledVerticalScrollFactor
    val most = height * STEP
    val now = SystemClock.uptimeMillis()
    val finger = arrayOf(MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_MOUSE })
    val at = arrayOf(MotionEvent.PointerCoords().apply { x = width * 0.55f; y = height * 0.6f; setAxisValue(MotionEvent.AXIS_VSCROLL, -by.coerceIn(-most, most) / notch) })
    ownWheel = true
    // And away again, or what lies there would look pointed at.
    for (action in listOf(MotionEvent.ACTION_SCROLL, MotionEvent.ACTION_HOVER_EXIT)) {
        val event = MotionEvent.obtain(now, now, action, 1, finger, at, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0)
        dispatchGenericMotionEvent(event)
        event.recycle()
    }
    ownWheel = false
}

/** The wheel of a mouse over a map or an object, whose camera is [of]: [zoom] by a factor, towards a point. */
fun Modifier.zoomByWheel(of: Any, zoom: (Float, Offset) -> Unit) = pointerInput(of) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            if (event.type != PointerEventType.Scroll || ownWheel) continue
            event.changes.forEach { c ->
                zoom(exp(-c.scrollDelta.y * 0.18f), c.position)
                c.consume()
            }
        }
    }
}

private val KeyEvent.way: Offset?
    get() = when (key) {
        Key.DirectionLeft -> Offset(-1f, 0f)
        Key.DirectionRight -> Offset(1f, 0f)
        Key.DirectionUp -> Offset(0f, -1f)
        Key.DirectionDown -> Offset(0f, 1f)
        else -> null
    }

private val KeyEvent.isOk get() = key == Key.DirectionCenter || key == Key.Enter || key == Key.NumPadEnter

/**
 * Something that a finger drags, for keys: OK takes hold of it, the arrows then move it, OK taps
 * its middle, and Back lets go. The movement is that of a finger, so nothing else has to know.
 * With [pad] the finger goes the way of the arrow and stays there, as on a pad to walk with.
 * With [alone] nothing else can be chosen, and the arrows move it at once.
 */
@Composable
fun Modifier.steerable(pad: Boolean = false, alone: Boolean = false): Modifier {
    val view = LocalView.current
    val focus = LocalFocusManager.current
    val keys = LocalInputModeManager.current.inputMode == InputMode.Keyboard
    val self = remember { FocusRequester() }
    var chosen by remember { mutableStateOf(false) }
    var held by remember { mutableStateOf(alone) }
    if (!pad) {
        DisposableEffect(self) {
            val before = canvas
            canvas = self
            onDispose { if (canvas === self) { canvas = before; onCanvas = false } }
        }
        LaunchedEffect(self, keys) { if (keys) self.requestFocus() }
    }
    var way by remember { mutableStateOf<Offset?>(null) }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    BackHandler(held && !alone) { held = false; way = null }
    LaunchedEffect(way) {
        val w = way ?: return@LaunchedEffect
        val finger = Finger(view, bounds.center)
        try {
            val start = withFrameNanos { it }
            var last = start
            val speed = min(bounds.width, bounds.height) * 0.9f
            if (pad) finger.move(w * (min(bounds.width, bounds.height) * 0.4f), Float.MAX_VALUE)
            while (true) withFrameNanos { now ->
                if (!pad) finger.move(w * (-speed * (now - last) / 1e9f), min(bounds.width, bounds.height) * 0.4f)
                last = now
            }
        } finally {
            finger.lift()
        }
    }
    val hint = stringResource(if (held) R.string.keys_held else R.string.keys_hold)
    val density = LocalDensity.current
    val around = safeEdges()
    val top = around.getTop(density)
    val edge = around.getRight(density, LayoutDirection.Ltr)
    val measurer = rememberTextMeasurer()
    val scheme = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.labelLarge.copy(color = scheme.onPrimary)
    return this
        .onGloballyPositioned { bounds = it.boundsInRoot() }
        .onFocusChanged {
            chosen = it.isFocused
            if (!pad) onCanvas = chosen
            if (!chosen) { held = alone; way = null }
        }
        .onPreviewKeyEvent { e ->
            when {
                e.isOk -> {
                    if (e.type == KeyEventType.KeyUp) { if (held && !pad) Finger(view, bounds.center).lift() else held = !held }
                    true
                }
                // The buttons lie on it, so none of them is to its left or right: they come one after the other.
                !held -> e.way?.let { w ->
                    if (!pad && e.type == KeyEventType.KeyDown) focus.moveFocus(if (w.x + w.y > 0) FocusDirection.Next else FocusDirection.Previous)
                    !pad
                } ?: false
                e.way != null -> {
                    way = if (e.type == KeyEventType.KeyUp) null else e.way
                    true
                }
                else -> false
            }
        }
        .focusRequester(self)
        .focusable()
        .drawWithContent {
            drawContent()
            if (!chosen || !keys || pad || alone) return@drawWithContent
            if (held) for (color in listOf(scheme.surface, scheme.primary)) {
                val arm = 11.dp.toPx()
                val wide = if (color == scheme.surface) 5.dp.toPx() else 2.dp.toPx()
                drawLine(color, center - Offset(arm, 0f), center + Offset(arm, 0f), wide)
                drawLine(color, center - Offset(0f, arm), center + Offset(0f, arm), wide)
            }
            val text = measurer.measure(hint, style)
            val pad = 12.dp.toPx()
            // At the top right, beside the buttons that are there on these pages.
            val at = Offset(size.width - edge - text.size.width - pad - 68.dp.toPx(), top + 20.dp.toPx())
            drawRoundRect(scheme.primary, at - Offset(pad, pad * 0.6f), Size(text.size.width + pad * 2, text.size.height + pad * 1.2f), CornerRadius(pad * 1.5f))
            drawText(text, topLeft = at)
        }
}

/** A finger on [view], put down at [home]. */
private class Finger(private val view: View, private val home: Offset) {
    private var down = SystemClock.uptimeMillis()
    private var at = home

    init { send(MotionEvent.ACTION_DOWN) }

    /** Drags; after [far] the finger is lifted and put back to the middle. */
    fun move(by: Offset, far: Float) {
        at += by
        send(MotionEvent.ACTION_MOVE)
        if ((at - home).getDistance() < far) return
        lift()
        down = SystemClock.uptimeMillis()
        at = home
        send(MotionEvent.ACTION_DOWN)
    }

    fun lift() = send(MotionEvent.ACTION_UP)

    private fun send(action: Int) {
        val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, at.x, at.y, 0)
        event.source = InputDevice.SOURCE_TOUCHSCREEN
        view.dispatchTouchEvent(event)
        event.recycle()
    }
}
