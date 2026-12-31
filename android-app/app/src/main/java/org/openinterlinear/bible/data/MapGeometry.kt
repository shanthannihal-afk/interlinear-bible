package org.openinterlinear.bible.data

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/*
 * The maps' own coordinates: x is the longitude in degrees, y grows southwards and is
 * stretched towards the poles (Mercator), so shapes keep their look at every zoom.
 */
object Mercator {
    /** Map y of a latitude; the poles themselves are infinitely far away. */
    fun y(lat: Double): Float = Math.toDegrees(-ln(tan(PI / 4 + Math.toRadians(lat.coerceIn(-85.0511, 85.0511)) / 2))).toFloat()

    fun lat(y: Float): Double = Math.toDegrees(2 * atan(exp(-Math.toRadians(y.toDouble()))) - PI / 2)

    /** Kilometres in one degree of map x at map height [y]. */
    fun kmPerDegree(y: Float): Double = 111.32 * cos(Math.toRadians(lat(y)))

    /** Distance over the earth in kilometres. */
    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val a = sin(Math.toRadians(lat2 - lat1) / 2)
        val b = sin(Math.toRadians(lon2 - lon1) / 2)
        return 2 * 6371 * asin(min(1.0, sqrt(a * a + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * b * b)))
    }
}

/** A rectangle on the map, in map coordinates. */
data class MapBox(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width get() = right - left
    val height get() = bottom - top
    val centerX get() = (left + right) / 2
    val centerY get() = (top + bottom) / 2

    fun overlaps(o: MapBox) = left < o.right && right > o.left && top < o.bottom && bottom > o.top
    fun inside(o: MapBox) = left >= o.left && right <= o.right && top >= o.top && bottom <= o.bottom
    fun contains(x: Float, y: Float) = x in left..right && y in top..bottom
    fun moved(dx: Float) = MapBox(left + dx, top, right + dx, bottom)

    companion object {
        /** The whole earth but for its poles: as high as it is wide. */
        val WORLD = MapBox(-180f, -180f, 180f, 180f)

        fun of(west: Double, south: Double, east: Double, north: Double) =
            MapBox(west.toFloat(), Mercator.y(north), east.toFloat(), Mercator.y(south))

        fun of(lines: List<MapLine>): MapBox = MapBox(
            lines.minOf { it.box.left }, lines.minOf { it.box.top }, lines.maxOf { it.box.right }, lines.maxOf { it.box.bottom },
        )
    }
}

/**
 * One picture of the map, [width] × [height] pixels: the map point [x], [y] lies at the pixel
 * [originX], [originY], and a degree of longitude takes [scale] pixels.
 */
class MapFrame(val x: Float, val y: Float, val scale: Float, val originX: Float, val originY: Float, val width: Float, val height: Float) {
    fun screenX(mx: Float) = (mx - x) * scale + originX
    fun screenY(my: Float) = (my - y) * scale + originY

    /** The part of the map in the picture. */
    val visible = MapBox(x - originX / scale, y - originY / scale, x + (width - originX) / scale, y + (height - originY) / scale)

    /** Where this picture's left edge goes when it is laid over [view], enlarged by [enlargedFor]. */
    fun leftOn(view: MapFrame) = view.screenX(visible.left)
    fun topOn(view: MapFrame) = view.screenY(visible.top)
    fun enlargedFor(view: MapFrame) = view.scale / scale

    /** Whether this picture, laid over [view], fills all of it. */
    fun covers(view: MapFrame) = view.visible.inside(visible)
}

/** A line or an outline: [points] are map x, y pairs. */
class MapLine(val points: FloatArray) {
    val box: MapBox = run {
        var l = Float.MAX_VALUE; var t = Float.MAX_VALUE; var r = -Float.MAX_VALUE; var b = -Float.MAX_VALUE
        for (i in points.indices step 2) {
            l = min(l, points[i]); r = max(r, points[i])
            t = min(t, points[i + 1]); b = max(b, points[i + 1])
        }
        MapBox(l, t, r, b)
    }

    /** Whether the outline goes round a point. */
    fun contains(x: Float, y: Float): Boolean {
        if (!box.contains(x, y)) return false
        var odd = false
        var j = points.size - 2
        for (i in points.indices step 2) {
            val yi = points[i + 1]
            val yj = points[j + 1]
            if ((yi > y) != (yj > y) && x < (points[j] - points[i]) * (y - yi) / (yj - yi) + points[i]) odd = !odd
            j = i
        }
        return odd
    }

    companion object {
        /** From longitude, latitude pairs. */
        fun of(lonLat: FloatArray) = MapLine(FloatArray(lonLat.size) { if (it % 2 == 0) lonLat[it] else Mercator.y(lonLat[it].toDouble()) })

        /**
         * An outline with its corners rounded off, for kingdoms whose borders are only
         * roughly known: a soft edge promises no more than that.
         */
        fun rounded(lonLat: FloatArray): MapLine {
            val p = of(lonLat).points
            val n = p.size / 2
            val out = ArrayList<Float>(n * 12)
            for (i in 0 until n) {
                val a = (i + n - 1) % n
                val b = (i + 1) % n
                val x = p[2 * i]; val y = p[2 * i + 1]
                // Start and end the curve up to 40% of the way to the neighbours, at most 1.2° away.
                fun toward(j: Int): Pair<Float, Float> {
                    val dx = p[2 * j] - x; val dy = p[2 * j + 1] - y
                    val f = min(0.4f, 1.2f / max(hypot(dx, dy), 1e-6f))
                    return x + dx * f to y + dy * f
                }
                val (x0, y0) = toward(a)
                val (x1, y1) = toward(b)
                for (s in 0..STEPS) {
                    val t = s / STEPS.toFloat()
                    val u = 1 - t
                    out += u * u * x0 + 2 * u * t * x + t * t * x1
                    out += u * u * y0 + 2 * u * t * y + t * t * y1
                }
            }
            return MapLine(out.toFloatArray())
        }

        private const val STEPS = 5
    }
}

/**
 * The way of a journey: a line that can be followed step by step. Distances along it are in map
 * units, so a traveller keeps one pace on the screen. [sea]: from which point to which it goes by ship.
 */
class Way(val line: MapLine, sea: List<IntRange>) {
    private val p = line.points
    private val run = FloatArray(p.size / 2).also { for (i in 1 until it.size) it[i] = it[i - 1] + hypot(p[2 * i] - p[2 * i - 2], p[2 * i + 1] - p[2 * i - 1]) }
    val length = run.last()

    /** A stretch all by land or all by sea, between two distances along the way. */
    class Stretch(val from: Float, val to: Float, val sea: Boolean, val line: MapLine)

    val stretches: List<Stretch> = buildList {
        val last = run.size - 1
        var i = 0
        while (i < last) {
            val ship = sea.firstOrNull { i >= it.first && i < it.last }
            val end = ship?.last ?: sea.filter { it.first > i }.minOfOrNull { it.first } ?: last
            add(Stretch(run[i], run[end], ship != null, MapLine(p.copyOfRange(2 * i, 2 * end + 2))))
            i = end
        }
    }

    /** How far along the way its [point] is. */
    fun at(point: Int) = run[point]

    fun bySea(d: Float) = stretches.firstOrNull { d < it.to }?.sea ?: stretches.last().sea

    /** Whether most of the way between two distances goes by ship. */
    fun mostlySea(from: Float, to: Float) =
        stretches.sumOf { if (it.sea) (min(to, it.to) - max(from, it.from)).coerceAtLeast(0f).toDouble() else 0.0 } > (to - from) / 2

    /** The point before [d], or the first. */
    private fun before(d: Float): Int {
        var lo = 0
        var hi = run.size - 2
        while (lo < hi) { val m = (lo + hi + 1) / 2; if (run[m] <= d) lo = m else hi = m - 1 }
        return lo
    }

    private inline fun <T> between(d: Float, f: (i: Int, t: Float) -> T): T {
        val i = before(d)
        val step = run[i + 1] - run[i]
        return f(i, if (step <= 0f) 0f else ((d - run[i]) / step).coerceIn(0f, 1f))
    }

    fun x(d: Float) = between(d) { i, t -> p[2 * i] + (p[2 * i + 2] - p[2 * i]) * t }
    fun y(d: Float) = between(d) { i, t -> p[2 * i + 1] + (p[2 * i + 3] - p[2 * i + 1]) * t }

    /** Which way the traveller faces at [d], in map units along the way. */
    fun dx(d: Float) = between(d) { i, _ -> p[2 * i + 2] - p[2 * i] }
    fun dy(d: Float) = between(d) { i, _ -> p[2 * i + 3] - p[2 * i + 1] }

    /** The line from one distance to another. */
    fun part(from: Float, to: Float): MapLine {
        val a = before(from)
        val z = before(to)
        val out = FloatArray(2 * (z - a) + 4)
        out[0] = x(from); out[1] = y(from)
        p.copyInto(out, 2, 2 * a + 2, 2 * z + 2)
        out[out.size - 2] = x(to); out[out.size - 1] = y(to)
        return MapLine(out)
    }
}

/** The coasts, lakes and rivers of the whole world, and today's borders. */
class MapWorld(shapes: List<MapShape>) {
    /** Outlines whose inside is land; [seas] are the seas within them (the Caspian). */
    val land = shapes.filter { it.kind == "land" }.map { MapLine.of(whole(it.points)) }
    val seas = shapes.filter { it.kind == "hole" }.map { MapLine.of(it.points) }
    val lakes = shapes.filter { it.kind == "lake" }.map { MapLine.of(it.points) }
    val rivers = shapes.filter { it.kind == "river" }.map { MapLine.of(it.points) }
    val borders = shapes.filter { it.kind == "border" }.map { MapLine.of(it.points) }

    /** Land that is cut at the date line or the pole reaches a little beyond it, so that the cut is not drawn as a coast. */
    private fun whole(p: FloatArray) = FloatArray(p.size) {
        val v = p[it]
        if (it % 2 == 0) (if (v > 179.9f) 181f else if (v < -179.9f) -181f else v) else v
    }
}

/**
 * Turns outlines on the map into outlines on the screen: points closer together than a
 * pixel are dropped, and what lies outside the window is cut off, since older phones do
 * not draw a shape much larger than the screen. One instance per drawing thread.
 */
class MapClipper {
    private var a = FloatArray(4096)
    private var b = FloatArray(4096)

    /** The cut outline: [size] numbers (x, y pairs) of [points]. */
    val points: FloatArray get() = a
    var size = 0
        private set

    /** Screen = (map − [cx], [cy]) × [scale] + [ox], [oy], cut to the window. */
    fun outline(line: MapLine, cx: Float, cy: Float, scale: Float, ox: Float, oy: Float, window: MapBox) {
        val p = line.points
        if (a.size < p.size * 2) { a = FloatArray(p.size * 2); b = FloatArray(p.size * 2) }
        var n = 0
        var lx = Float.NaN
        var ly = Float.NaN
        for (i in p.indices step 2) {
            val x = (p[i] - cx) * scale + ox
            val y = (p[i + 1] - cy) * scale + oy
            if (abs(x - lx) + abs(y - ly) < 1.2f) continue // false for the first point (NaN)
            a[n++] = x; a[n++] = y
            lx = x; ly = y
        }
        size = n
        val box = line.box
        fun sx(v: Float) = (v - cx) * scale + ox
        fun sy(v: Float) = (v - cy) * scale + oy
        if (sx(box.left) < window.left) cut(0, window.left, 1f)
        if (sx(box.right) > window.right) cut(0, window.right, -1f)
        if (sy(box.top) < window.top) cut(1, window.top, 1f)
        if (sy(box.bottom) > window.bottom) cut(1, window.bottom, -1f)
    }

    /** Keeps the part of the outline on one side of an edge (Sutherland–Hodgman). */
    private fun cut(axis: Int, edge: Float, side: Float) {
        if (size == 0) return
        if (b.size < size * 2 + 8) b = FloatArray(size * 2 + 8)
        var n = 0
        var px = a[size - 2]
        var py = a[size - 1]
        var pd = ((if (axis == 0) px else py) - edge) * side
        for (i in 0 until size step 2) {
            val x = a[i]
            val y = a[i + 1]
            val d = ((if (axis == 0) x else y) - edge) * side
            if ((d >= 0) != (pd >= 0)) {
                val t = pd / (pd - d)
                b[n++] = px + (x - px) * t
                b[n++] = py + (y - py) * t
            }
            if (d >= 0) { b[n++] = x; b[n++] = y }
            px = x; py = y; pd = d
        }
        val swap = a; a = b; b = swap
        size = n
    }
}
