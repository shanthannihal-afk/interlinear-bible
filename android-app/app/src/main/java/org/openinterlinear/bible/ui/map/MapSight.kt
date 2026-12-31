package org.openinterlinear.bible.ui.map

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh
import org.openinterlinear.bible.data.MapBox
import org.openinterlinear.bible.data.Mercator
import org.openinterlinear.bible.data.Relief

/**
 * How the map is seen: far out as the round earth, closer in as level land that may lean back by [angle]
 * (radians) with its hills standing up. [round] is 1 for the globe and 0 for level land; between them the one
 * turns into the other. The map point [x], [y] is at [midX], [midY] on the screen, where a degree of longitude
 * takes [scale] pixels; [bearing] (radians, clockwise from north) is the direction at the top of the screen.
 */
class MapSight(
    val x: Float, val y: Float, val scale: Float, private val angle: Float, private val bearing: Float, val round: Float,
    private val midX: Float, private val midY: Float, private val width: Float, private val height: Float, density: Float, private val relief: Relief?,
) {
    /** How much shorter the land looks from the foot of the screen to its top: 1 on a map that does not lean. */
    val c = cos(angle)
    private val s = sin(angle)
    private val cosB = cos(bearing)
    private val sinB = sin(bearing)

    /** How far away the eye is, in pixels: farther from the globe, so that more of it can be seen. */
    private val far = height * (1.5f + 1.5f * round)

    // Where on the earth the middle of the map is, and how large the earth is on the screen.
    private val sin0 = tanh(-y * RAD)
    private val cos0 = 1 / cosh(y * RAD)
    /** The earth's radius in pixels. */
    val radius = scale / RAD / cos0

    // From the middle of the earth to the eye, as a direction in the screen's axes (down, out of the ground).
    private val eyeDown: Float
    private val eyeUp: Float
    /** The cosine of the angle between the point of the earth right under the eye and the horizon. */
    private val rim: Float
    init {
        val d = far * s
        val u = far * c + radius
        val away = sqrt(d * d + u * u)
        eyeDown = d / away
        eyeUp = u / away
        rim = radius / away
    }

    /** Whether hills stand up. */
    val hilly = relief != null && angle > 0.002f
    /** Mountains are drawn this many times too high, or from so far above they would not be seen. */
    val times: Float = max(2f, 80f / (scale / density).pow(0.53f))
    // They rise as the map leans back.
    private val pixelsPerMetre = if (hilly) times * scale / (Mercator.kmPerDegree(y).toFloat() * 1000) * min(angle / 0.3f, 1f) else 0f

    /** The height that stays level with the map: that of the country around the middle, so a moving map does not bob. */
    private val level: Float = if (relief == null || !hilly) 0f else relief.let { relief ->
        val step = width / scale / 8
        var sum = 0f
        for (i in -3..3) for (j in -3..3) sum += relief.height(x + i * step, y + j * step)
        sum / 49
    }

    /** What [forward] has found: where a point is on the screen, how near it is (1 at the middle), and how far this side of the horizon. */
    private var outX = 0f
    private var outY = 0f
    private var near = 1f
    private var front = 1f

    fun screen(mx: Float, my: Float): Offset {
        forward(mx, my, if (hilly) relief!!.height(mx, my) else level)
        return Offset(outX, outY)
    }

    /** How well a point can be seen: 0 behind the earth, 1 well this side of the horizon. */
    fun front(mx: Float, my: Float): Float {
        if (round == 0f) return 1f
        forward(mx, my, level)
        return (front / 0.24f).coerceIn(0f, 1f)
    }

    /** How large things are drawn at a point, compared with the middle of the map. */
    fun nearness(mx: Float, my: Float): Float {
        forward(mx, my, level)
        // On the globe a degree of longitude is shorter in the north than in the south, unlike on the map.
        return near * (1 + (1 / cosh(my * RAD) / cos0 - 1) * round)
    }

    private fun forward(mx: Float, my: Float, metres: Float) {
        val d = turn(mx - x)
        place(d, sin(d * RAD), cos(d * RAD), my, tanh(-my * RAD), 1 / cosh(my * RAD), (metres - level) * pixelsPerMetre)
    }

    /** The point [d] degrees of longitude from the middle, its latitude given by [sinLat] and [cosLat], standing [up] pixels high. */
    private fun place(d: Float, sinD: Float, cosD: Float, my: Float, sinLat: Float, cosLat: Float, up: Float) {
        val east = d * scale
        val north = (y - my) * scale
        front = 1f
        if (round > 0f) {
            val e = cosLat * sinD
            val n = cos0 * sinLat - sin0 * cosLat * cosD
            var px = e * cosB - n * sinB
            var py = -(e * sinB + n * cosB)
            var pz = sin0 * sinLat + cos0 * cosLat * cosD
            val q = py * eyeDown + pz * eyeUp
            front = q - rim
            if (q < rim) {
                // Behind the earth: drawn back to the horizon, where it takes no room.
                val oy = py - q * eyeDown
                val oz = pz - q * eyeUp
                val long = sqrt(1 - rim * rim) / max(sqrt(px * px + oy * oy + oz * oz), 1e-6f)
                px *= long
                py = rim * eyeDown + oy * long
                pz = rim * eyeUp + oz * long
            }
            val r = radius + up
            // What lies on the other side stays on the globe until it is out of sight, so the map never tears.
            val flat = (1 - round) * (1 - smooth((abs(d) - 90) / 60))
            val gx = east * cosB - north * sinB
            val gy = -(east * sinB + north * cosB)
            settle(px * r + (gx - px * r) * flat, py * r + (gy - py * r) * flat, (pz * r - radius) * (1 - flat) + up * flat)
            return
        }
        val gx = east * cosB - north * sinB
        val gy = -(east * sinB + north * cosB)
        settle(gx, gy, up)
    }

    /** From the ground, whose axes run right, down the screen and up out of it, to the screen. */
    private fun settle(gx: Float, gy: Float, z: Float) {
        near = far / max(far - gy * s - z * c, far * NEAREST)
        outX = midX + gx * near
        outY = midY + (gy * c - z * s) * near
    }

    /** Where the corners of a tile's net are on the screen, as x, y pairs in [out]. */
    fun lay(net: MapNet, out: FloatArray) {
        val n = net.size
        var k = 0
        for (b in 0..n) for (a in 0..n) {
            val i = net.column(a, b)
            val j = net.row(a, b)
            val d = net.across[i]
            place(d, net.sinD[i], net.cosD[i], net.ys[j], net.sinLat[j], net.cosLat[j], if (hilly && net.heights != null) (net.heights[j * (n + 1) + i] - level) * pixelsPerMetre else -level * pixelsPerMetre)
            out[k++] = outX
            out[k++] = outY
        }
    }

    /** The same distance east or west, the short way round the earth. */
    fun turn(d: Float): Float = if (d > 180f) d - 360f * ((d + 180f) / 360f).toInt() else if (d < -180f) d + 360f * ((180f - d) / 360f).toInt() else d

    /** The map point under a point of the screen, as if the land were level; null for the sky. */
    fun map(at: Offset): Offset? {
        val u = at.x - midX
        val v = at.y - midY
        if (round == 0f) return onLevel(u, v)
        // A ray from the eye through the screen meets the earth, or passes by it.
        val ey = far * s
        val ez = far * c
        val dx = u
        val dy = v * c - ey
        val dz = -v * s - ez
        val a = dx * dx + dy * dy + dz * dz
        val b = ey * dy + (ez + radius) * dz
        val k = ey * ey + (ez + radius) * (ez + radius) - radius * radius
        val root = b * b - a * k
        if (root < 0) return if (round == 1f) null else settled(onLevel(u, v), at)
        val t = (-b - sqrt(root)) / a
        val px = t * dx / radius
        val py = (ey + t * dy) / radius
        val pz = (ez + t * dz + radius) / radius
        val found = unturn(px, py, pz)
        return if (round == 1f) found else settled(found, at)
    }

    private fun onLevel(u: Float, v: Float): Offset {
        // Far up the screen is the sky.
        val gy = max(v * far / max(c * far + v * s, 1f), -height * 1.45f)
        val gx = u * (far - gy * s) / far
        return Offset(x + (gx * cosB - gy * sinB) / scale, y + (gx * sinB + gy * cosB) / scale)
    }

    /** The map point in a direction from the middle of the earth, given in the screen's axes. */
    private fun unturn(px: Float, py: Float, pz: Float): Offset {
        val e = px * cosB - py * sinB
        val n = -px * sinB - py * cosB
        val sinLat = (pz * sin0 + n * cos0).coerceIn(-0.99999f, 0.99999f)
        return Offset(x + atan2(e, pz * cos0 - n * sin0) / RAD, -0.5f * ln((1 + sinLat) / (1 - sinLat)) / RAD)
    }

    /** Steps from a first [guess] to the map point that is really drawn at [at], while the globe is turning into level land. */
    private fun settled(guess: Offset, at: Offset): Offset? {
        var mx = guess.x
        var my = guess.y
        val h = 2f / scale
        repeat(8) {
            forward(mx, my, level)
            val fx = outX - at.x
            val fy = outY - at.y
            if (abs(fx) + abs(fy) < 0.5f) return Offset(mx, my)
            val x0 = outX
            val y0 = outY
            forward(mx + h, my, level)
            val ax = (outX - x0) / h
            val ay = (outY - y0) / h
            forward(mx, my + h, level)
            val bx = (outX - x0) / h
            val by = (outY - y0) / h
            val det = ax * by - bx * ay
            if (abs(det) < 1e-6f) return null
            mx -= ((fx * by - fy * bx) / det).coerceIn(-20f, 20f)
            my -= ((fy * ax - fx * ay) / det).coerceIn(-20f, 20f)
        }
        forward(mx, my, level)
        return if (abs(outX - at.x) + abs(outY - at.y) < 24f) Offset(mx, my) else null
    }

    /** The part of the map that may be on the screen; more than that to the south, whose hills reach up into it. */
    val visible: MapBox by lazy {
        var l = Float.MAX_VALUE; var t = Float.MAX_VALUE; var r = -Float.MAX_VALUE; var b = -Float.MAX_VALUE
        var sky = false
        for (i in 0..EDGE) for (p in arrayOf(
            Offset(width * i / EDGE, 0f), Offset(width * i / EDGE, height), Offset(0f, height * i / EDGE), Offset(width, height * i / EDGE),
        )) {
            val m = map(p)
            if (m == null) { sky = true; continue }
            l = min(l, m.x); r = max(r, m.x); t = min(t, m.y); b = max(b, m.y)
        }
        if (sky || l > r) MapBox(x - 180f, -180f, x + 180f, 180f)
        else MapBox(l, t, r, b + min(height * 0.12f, 2500 * pixelsPerMetre) / scale)
    }

    /** Whether a point is on this side of the earth and not farther than [spare] degrees outside the screen. */
    fun shows(mx: Float, my: Float, spare: Float): Boolean {
        val v = visible
        val near = x + turn(mx - x)
        return near >= v.left - spare && near <= v.right + spare && my >= v.top - spare && my <= v.bottom + spare && (round == 0f || front(mx, my) > 0f)
    }

    /** Whether some of [box] may be on the screen. */
    fun mayShow(box: MapBox) = round > 0.5f || visible.let { it.overlaps(box) || (it.left < -180f && it.overlaps(box.moved(-360f))) || (it.right > 180f && it.overlaps(box.moved(360f))) }

    /** The edge of the earth as x, y pairs on the screen. */
    fun horizon(): FloatArray {
        val out = FloatArray(2 * RIM)
        val long = sqrt(1 - rim * rim) * 0.9999f
        for (i in 0 until RIM) {
            val a = i * 2 * Math.PI.toFloat() / RIM
            // Around the direction of the eye, one axis to the right and one across both.
            val px = cos(a) * long
            val py = rim * eyeDown + sin(a) * long * eyeUp
            val pz = rim * eyeUp - sin(a) * long * eyeDown
            val m = unturn(px, py, pz)
            forward(m.x, m.y, level)
            out[2 * i] = outX
            out[2 * i + 1] = outY
        }
        return out
    }

    /** Whether there is sky around the earth somewhere on the screen. */
    val sky: Boolean by lazy { round > 0f && listOf(Offset(0f, 0f), Offset(width, 0f), Offset(0f, height), Offset(width, height)).any { map(it) == null } }

    companion object {
        const val RAD = (Math.PI / 180).toFloat()
        /** Nothing is drawn nearer to the eye than this part of its distance. */
        private const val NEAREST = 0.25f
        private const val EDGE = 8
        private const val RIM = 96

        /** How large the globe has to be (its radius) to fill a screen up to its corners. */
        fun filling(width: Float, height: Float): Float {
            val d = hypot(width, height) / 2
            val a = d * d / (height * 3)
            return a + hypot(a, d)
        }

        fun smooth(t: Float) = t.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

        /** How long a degree of longitude is at map height [y], compared with the equator. */
        fun slim(y: Float) = 1 / cosh(y * RAD)

        /** The angle between two places as seen from the middle of the earth, in degrees. */
        fun apart(x1: Float, y1: Float, x2: Float, y2: Float): Float {
            val a = tanh(-y1 * RAD)
            val b = tanh(-y2 * RAD)
            val q = a * b + slim(y1) * slim(y2) * cos((x2 - x1) * RAD)
            return 90f - asin(q.coerceIn(-1f, 1f)) / RAD
        }
    }
}

/**
 * The net of [size] × [size] meshes that a square tile of the map is laid over the earth with. Its rows run from
 * far to near when the direction [quarter] (0 north, 1 east, 2 south, 3 west) is at the top of the screen, so that
 * what is nearer hides what is behind it.
 */
class MapNet(val left: Float, val top: Float, val degrees: Float, val size: Int, private val quarter: Int, relief: Relief?) {
    private val xs = FloatArray(size + 1) { left + degrees * it / size }
    val ys = FloatArray(size + 1) { top + degrees * it / size }
    val sinLat = FloatArray(size + 1) { tanh(-ys[it] * MapSight.RAD) }
    val cosLat = FloatArray(size + 1) { MapSight.slim(ys[it]) }
    /** Metres above the sea at each corner, row by row from the north, or null where all is level. */
    val heights = relief?.let { r -> FloatArray((size + 1) * (size + 1)) { r.height(xs[it % (size + 1)], ys[it / (size + 1)]) } }

    // How far the columns are from the middle of the map just now.
    val across = FloatArray(size + 1)
    val sinD = FloatArray(size + 1)
    val cosD = FloatArray(size + 1)

    fun turnTo(sight: MapSight) {
        for (i in 0..size) {
            val d = sight.turn(xs[i] - sight.x)
            across[i] = d
            sinD[i] = sin(d * MapSight.RAD)
            cosD[i] = cos(d * MapSight.RAD)
        }
    }

    /** Which column and row of the map a corner of the picture is: [a] counts from its left, [b] from its top. */
    fun column(a: Int, b: Int) = when (quarter) { 0 -> a; 1 -> size - b; 2 -> size - a; else -> b }
    fun row(a: Int, b: Int) = when (quarter) { 0 -> b; 1 -> a; 2 -> size - b; else -> size - a }
}
