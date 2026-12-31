package org.openinterlinear.bible.three

import kotlin.math.sqrt

/**
 * Keeps a moving picture fluent on every phone: from how long the last pictures took it says how
 * many points the next may have. A picture that stands still is drawn in full.
 */
class Pace(/** What one picture of a moving scene may take, in milliseconds. */ private val goal: Float = 22f,
    /** What one picture that stands still may take. */ private val patience: Float = 400f) {
    /** How wide and high a moving picture is drawn, as a part of the screen. */
    var moving = 1f
        private set
    /** The same for a picture that stands still; less than all of it only on a very slow phone. */
    var still = 1f
        private set
    /** Whether anything was measured yet. */
    var known = false
        private set
    private var late = 0
    private var early = 0

    /** A picture drawn at [scale] took [ms]; in [detail] if nothing was simplified. */
    @Synchronized
    fun took(ms: Float, scale: Float, detail: Boolean) {
        known = true
        if (detail) {
            still = if (ms / (scale * scale) <= patience) 1f else step(scale * sqrt(patience / ms))
            if (moving == 1f && ms > goal * 1.3f && (++late >= 2 || ms > goal * 3)) down(scale, ms / LIGHTER)
            else if (ms <= goal * 1.3f) late = 0
            return
        }
        if (scale != moving) return
        if (ms > goal * 1.3f) {
            early = 0
            if (++late >= 2 || ms > goal * 3) down(scale, ms)
            return
        }
        late = 0
        val next = STEPS.lastOrNull { it > moving } ?: return
        val then = ms * (next / scale) * (next / scale) * if (next == 1f) LIGHTER else 1f
        if (then > goal * 0.85f) early = 0
        else if (++early >= 12) {
            early = 0
            moving = next
        }
    }

    private fun down(scale: Float, ms: Float) {
        late = 0
        early = 0
        moving = step(scale * sqrt(goal / ms)).coerceAtMost(STEPS[1])
    }

    private fun step(scale: Float) = STEPS.firstOrNull { it <= scale } ?: STEPS.last()

    private companion object {
        val STEPS = floatArrayOf(1f, 0.8f, 0.64f, 0.5f, 0.4f)
        /** How much longer the full detail takes than the simplified one. */
        const val LIGHTER = 1.5f
    }
}
