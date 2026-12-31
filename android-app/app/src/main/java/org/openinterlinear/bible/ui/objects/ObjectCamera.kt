package org.openinterlinear.bible.ui.objects

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.openinterlinear.bible.three.Eye
import org.openinterlinear.bible.three.Mesh
import org.openinterlinear.bible.three.distanceFor
import org.openinterlinear.bible.three.orbit

/** Looks at an object from outside: turned with one finger, nearer with two. Angles in degrees. */
class ObjectCamera(private val homeYaw: Float, private val homePitch: Float, private val homeZoom: Float = 1f) {
    var yaw by mutableFloatStateOf(homeYaw)
        private set
    var pitch by mutableFloatStateOf(homePitch)
        private set
    var zoom by mutableFloatStateOf(homeZoom)
        private set
    /** How far the point looked at has moved from the object's middle, in the object's own radius. */
    private var aim by mutableStateOf(Offset.Zero)
    private var moving: Job? = null

    /** Whether the reader has turned it, or it still stands as it came. */
    var touched by mutableStateOf(false)
        private set

    /** While someone stands before something great, the view stays on their side of it: from behind it would be inside the walls. */
    var before = false

    private fun kept(yaw: Float): Float {
        if (!before) return yaw
        val home = homeYaw + 360 * kotlin.math.round((this.yaw - homeYaw) / 360)
        return yaw.coerceIn(home - 45, home + 35)
    }

    fun stop() {
        moving?.cancel()
    }

    /** A drag of [d] pixels on a picture [height] high; all the way across is half a turn. */
    fun turn(d: Offset, height: Float) {
        if (!d.x.isFinite() || !d.y.isFinite() || height <= 0) return
        touched = true
        yaw = kept(yaw - d.x / height * 260)
        pitch = (pitch + d.y / height * 160).coerceIn(LOWEST, HIGHEST)
    }

    fun pinch(by: Float, pan: Offset, height: Float) {
        if (by.isFinite() && by > 0) zoom = (zoom * by).coerceIn(NEAR_ENOUGH, NEAREST)
        if (!pan.x.isFinite() || !pan.y.isFinite() || height <= 0) return
        touched = true
        val reach = 1f - 0.35f / zoom
        aim = Offset((aim.x - pan.x / height * 2.2f / zoom).coerceIn(-reach, reach), (aim.y + pan.y / height * 2.2f / zoom).coerceIn(-reach, reach))
    }

    /** The turn goes on for a moment after the finger leaves, [speed] pixels a second. */
    fun fling(scope: CoroutineScope, speed: Offset, height: Float) {
        if (!speed.x.isFinite() || !speed.y.isFinite()) return
        stop()
        moving = scope.launch {
            var last = 0f
            AnimationState(0f, 1f).animateDecay(exponentialDecay(frictionMultiplier = 1.4f)) {
                turn(speed * (value - last), height)
                last = value
            }
        }
    }

    fun zoomBy(scope: CoroutineScope, by: Float) = move(scope, to = (zoom * by).coerceIn(NEAR_ENOUGH, NEAREST))
    fun turnBy(scope: CoroutineScope, degrees: Float) = move(scope, kept(yaw + degrees))

    /** Back to how it was first shown. */
    fun home(scope: CoroutineScope) {
        touched = false
        val round = yaw - homeYaw
        move(scope, homeYaw + 360 * kotlin.math.round(round / 360), homePitch, homeZoom, Offset.Zero)
    }

    /** Comes [to] times nearer to the point [at] of [mesh] and looks at it. */
    fun lookAt(scope: CoroutineScope, mesh: Mesh, at: FloatArray, to: Float, pitch: Float) {
        val radius = radius(mesh.low, mesh.high)
        val a = Math.toRadians(homeYaw.toDouble()).toFloat()
        val b = Math.toRadians(pitch.toDouble()).toFloat()
        val x = at[0] - (mesh.low[0] + mesh.high[0]) / 2
        val y = at[1] - mesh.high[1] / 2
        val z = at[2] - (mesh.low[2] + mesh.high[2]) / 2
        // How far it lies to the right of the middle and above it, as seen from there.
        val aim = Offset(x * cos(a) - z * sin(a), y * cos(b) - sin(b) * (x * sin(a) + z * cos(a))) / radius
        move(scope, homeYaw + 360 * kotlin.math.round((yaw - homeYaw) / 360), pitch, to, aim, 900)
    }

    fun move(scope: CoroutineScope, yaw: Float = this.yaw, pitch: Float = this.pitch, to: Float = zoom, aim: Offset = this.aim, millis: Int = 500) {
        stop()
        val from = listOf(this.yaw, this.pitch, zoom)
        val was = this.aim
        moving = scope.launch {
            animate(0f, 1f, animationSpec = tween(millis)) { t, _ ->
                this@ObjectCamera.yaw = from[0] + (yaw - from[0]) * t
                this@ObjectCamera.pitch = from[1] + (pitch - from[1]) * t
                zoom = from[2] + (to - from[2]) * t
                this@ObjectCamera.aim = was + (aim - was) * t
            }
        }
    }

    /**
     * Where the eye stands to see [mesh] on a picture [width] by [height], of which the lowest
     * [covered] pixels are under a card and the highest [above] ones under a title, or in a low window the first [beside] ones. [raised] is how much higher the object is when opened;
     * [person] is the place of someone standing beside it, and [near] how far the view has gone from the whole object (0) to that person (1).
     */
    fun eye(mesh: Mesh, width: Int, height: Int, covered: Int, raised: Float, person: FloatArray?, near: Float = 0f, beside: Int = 0, above: Int = 0): Eye {
        val low = mesh.low.copyOf()
        val high = mesh.high.copyOf()
        high[1] += raised
        if (person != null) {
            low[0] = min(low[0], person[0] - 0.35f)
            high[1] = max(high[1], 1.72f)
            for (i in 0..2) {
                low[i] += (person[i] + ROUND_PERSON[i] - low[i]) * near
                high[i] += (person[i] + ROUND_PERSON[i + 3] - high[i]) * near
            }
        }
        return eye(low, high, width, height, covered, beside, above)
    }

    /** The same for whatever lies between the corners [low] and [high]. */
    fun eye(low: FloatArray, high: FloatArray, width: Int, height: Int, covered: Int, beside: Int = 0, above: Int = 0): Eye {
        val top = high[1]
        val radius = radius(low, high)
        val open = (height - covered - above).coerceAtLeast(height / 3)
        // The part that is not covered decides how far back to stand.
        val away = distanceFor(radius, FOV * open / height, (width - beside).coerceAtLeast(width / 3) / open.toFloat()) * 0.96f / zoom
        val a = Math.toRadians(yaw.toDouble()).toFloat()
        val seen = away * tan(Math.toRadians(FOV / 2.0)).toFloat()
        // Moves the point looked at across the picture, so that the object stands in the open part.
        val side = aim.x * radius - seen * beside / height
        val up = aim.y * radius - seen * (covered - above) / height
        val pitch = max(pitch, lowestPitch(top / 2, up, away))
        val b = Math.toRadians(pitch.toDouble()).toFloat()
        return orbit(
            (low[0] + high[0]) / 2 + side * cos(a) - up * sin(b) * sin(a), top / 2 + up * cos(b),
            (low[2] + high[2]) / 2 - side * sin(a) - up * sin(b) * cos(a), away, yaw, pitch, FOV,
        )
    }

    /** Whether a person beside [mesh] is hard to see when all of it is shown. */
    fun isGreat(mesh: Mesh) = radius(mesh.low, mesh.high) > GREAT

    /** Half the way from corner to corner, from the ground up. */
    private fun radius(low: FloatArray, high: FloatArray): Float {
        val w = high[0] - low[0]
        val d = high[2] - low[2]
        return 0.5f * sqrt(w * w + high[1] * high[1] + d * d)
    }

    companion object {
        /** What is seen around a person who stands before something great, in metres from the feet: the low corner and the high one. */
        private val ROUND_PERSON = floatArrayOf(-5f, 0f, -7f, 5f, 8f, 1f)
        /** Beside something larger than this, half the way from corner to corner, a person would be a speck. */
        private const val GREAT = 14f
        const val FOV = 30f
        const val LOWEST = -4f
        const val HIGHEST = 88f
        const val NEAR_ENOUGH = 0.6f
        const val NEAREST = 9f
    }
}

/** Where the point [x], [y], [z] of the world is on a picture [width] by [height]; null if it is behind the viewer. */
internal fun Eye.onPicture(x: Float, y: Float, z: Float, width: Int, height: Int): Offset? {
    val dx = x - this.x
    val dy = y - this.y
    val dz = z - this.z
    val far = -(turn[2] * dx + turn[6] * dy + turn[10] * dz)
    if (far <= 0.01f) return null
    val f = height / 2f / tan(Math.toRadians(fov / 2.0)).toFloat() / far
    return Offset(width / 2f + f * (turn[0] * dx + turn[4] * dy + turn[8] * dz), height / 2f - f * (turn[1] * dx + turn[5] * dy + turn[9] * dz))
}

/** Stands beside an object at its true size: a place on the ground and the way the eyes look. */
class WalkCamera(private val mesh: Mesh, private val enter: Boolean) {
    private val w = (mesh.high[0] - mesh.low[0]) / 2
    private val d = (mesh.high[2] - mesh.low[2]) / 2
    var x by mutableFloatStateOf(0f)
        private set
    var z by mutableFloatStateOf(startAway())
        private set
    /** Turned by the finger, on top of what the phone's own turning does. */
    var yaw by mutableFloatStateOf(0f)
        private set
    private var pitch by mutableFloatStateOf(startPitch())
    /** From the world to the phone, by the rotation sensor; null while it is silent. */
    var phone by mutableStateOf<FloatArray?>(null)
    private var facing: Float? = null

    /** Far enough to see most of it, but not so far that the size of something great is lost. */
    private fun startAway() = d + max(1.6f, min(max(w * 3.4f, mesh.high[1] * 1.3f), 4f + 0.6f * max(w, mesh.high[1])))
    /** Metres one walks in a second: a good pace, and faster round something as long as Noah's ark. */
    val pace: Float = max(1.5f, max(w, d) / 7)

    private fun startPitch() = -Math.toDegrees(kotlin.math.atan2((EYES - mesh.high[1] * 0.55f).toDouble(), startAway().toDouble())).toFloat()

    fun look(dx: Float, dy: Float, height: Float) {
        if (!dx.isFinite() || !dy.isFinite() || height <= 0) return
        yaw += dx / height * 70
        pitch = (pitch + dy / height * 70).coerceIn(-80f, 80f)
    }

    /** The way the eyes point along the ground, in radians; 0 is towards the object's back. */
    private fun heading(): Float = phone?.let { m ->
        // The third row of the matrix is what points out of the screen towards the viewer.
        val back = turned(m)
        kotlin.math.atan2(back[2], back[10])
    } ?: Math.toRadians(yaw.toDouble()).toFloat()

    /** One stride: [ahead] and [aside] in metres, stopping short of the object unless one can go in. */
    fun walk(ahead: Float, aside: Float) {
        val a = heading()
        val toX = x - ahead * sin(a) + aside * cos(a)
        val toZ = z - ahead * cos(a) - aside * sin(a)
        if (!toX.isFinite() || !toZ.isFinite()) return
        val far = FAR + max(w, d) * 3
        fun free(px: Float, pz: Float) = (enter || mesh.high[1] < 0.3f || kotlin.math.abs(px) > w + NEAR || kotlin.math.abs(pz) > d + NEAR) && kotlin.math.abs(px) < far && kotlin.math.abs(pz) < far
        if (free(toX, toZ)) { x = toX; z = toZ } else if (free(toX, z)) x = toX else if (free(x, toZ)) z = toZ
    }

    /** The first reading of the sensor counts as looking at the object. */
    fun sense(m: FloatArray) {
        if (facing == null) facing = kotlin.math.atan2(m[2], m[10])
        phone = m
    }

    private fun turned(m: FloatArray): FloatArray {
        val out = FloatArray(16)
        val round = FloatArray(16)
        android.opengl.Matrix.setRotateM(round, 0, Math.toDegrees((facing ?: 0f).toDouble()).toFloat() - yaw, 0f, 1f, 0f)
        android.opengl.Matrix.multiplyMM(out, 0, m, 0, round, 0)
        return out
    }

    fun eye(fov: Float): Eye {
        val m = phone ?: return FloatArray(16).let { t ->
            android.opengl.Matrix.setIdentityM(t, 0)
            android.opengl.Matrix.rotateM(t, 0, -pitch, 1f, 0f, 0f)
            android.opengl.Matrix.rotateM(t, 0, -yaw, 0f, 1f, 0f)
            Eye(x, EYES, z, t, fov)
        }
        return Eye(x, EYES, z, turned(m), fov)
    }

    companion object {
        /** The eyes of a person of 1.7 m. */
        const val EYES = 1.6f
        private const val NEAR = 0.35f
        private const val FAR = 12f
    }
}

/**
 * The lowest an eye may look from without sinking into the ground, which would hide the object: it looks at a point
 * [middle] high, moved [up] in the picture, from [away].
 */
internal fun lowestPitch(middle: Float, up: Float, away: Float): Float {
    val reach = kotlin.math.hypot(away, up)
    val sine = ((away * 0.015f - middle) / reach).coerceIn(-1f, 1f)
    return Math.toDegrees((kotlin.math.asin(sine) - kotlin.math.atan2(up, away)).toDouble()).toFloat()
}
