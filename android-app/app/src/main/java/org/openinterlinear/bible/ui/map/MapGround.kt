package org.openinterlinear.bible.ui.map

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import java.util.stream.IntStream
import org.openinterlinear.bible.data.AtlasRoute
import org.openinterlinear.bible.data.MapBox
import org.openinterlinear.bible.data.MapFrame
import org.openinterlinear.bible.data.MapLine
import org.openinterlinear.bible.data.Mercator
import org.openinterlinear.bible.data.OldRoad
import org.openinterlinear.bible.data.Relief
import org.openinterlinear.bible.data.Way

/** The hills as a picture: greener below, browner above, and shaded as if the sun stood in the north-west. */
class Shading(relief: Relief, dark: Boolean) {
    private val pictures = relief.grids.mapIndexed { n, g -> g.box to picture(n, g, dark, SOFT[n], STEEP[n]) }

    fun draw(scope: DrawScope, f: MapFrame) = with(scope) {
        for ((box, image) in pictures) if (box.overlaps(f.visible)) withTransform({
            translate(f.screenX(box.left), f.screenY(box.top))
            scale(box.width * f.scale / image.width, box.height * f.scale / image.height, Offset.Zero)
        }) { drawImage(image, filterQuality = FilterQuality.Low) }
    }

    /** [soft]: over how many degrees it fades out at its edges; [times]: how much steeper the slopes are lit than they are. */
    private fun picture(n: Int, g: Relief.Grid, dark: Boolean, soft: Float, times: Float): ImageBitmap {
        val table = tints(if (dark) DARK else LIGHT)
        val ice = (if (dark) DARK_ICE else ICE).toArgb()
        val bright = if (dark) 0.35f else 0.9f
        val deep = if (dark) 0.75f else 0.55f
        val shade = SHADE.toArgb()
        val pixels = IntArray(g.columns * g.rows)
        // Over a million points: rows side by side on all the processors, and nothing but plain numbers inside.
        IntStream.range(0, g.rows).parallel().forEach { j ->
            val y = g.top + (j + 0.5f) / g.per
            val slope = times / (2 * Mercator.kmPerDegree(y).toFloat() * 1000 / g.per)
            val row = j * g.columns
            val up = max(j - 1, 0) * g.columns
            val down = min(j + 1, g.rows - 1) * g.columns
            for (i in 0 until g.columns) {
                val h = g.heights[row + i].toInt()
                val dx = (g.heights[row + min(i + 1, g.columns - 1)] - g.heights[row + max(i - 1, 0)]) * slope
                val dy = (g.heights[down + i] - g.heights[up + i]) * slope
                // The light falls from the upper left; level land has none and no shade.
                val light = (0.5f * dx + 0.5f * dy + 0.707f) / sqrt(dx * dx + dy * dy + 1) - 0.707f
                val x = g.left + (i + 0.5f) / g.per
                val c = if (n == 0 && icy(x, y, h.toFloat())) ice else table[(h - LOWEST).coerceIn(0, table.size * STEP - 1) / STEP]
                val a = g.part(x, y, soft)
                pixels[row + i] = blend(c, if (light > 0) -1 else shade, if (light > 0) light * bright else -light * deep, a * a * (3 - 2 * a))
            }
        }
        return Bitmap.createBitmap(pixels, g.columns, g.rows, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    /** [part] of the way from one colour to another, [alpha] opaque. */
    private fun blend(from: Int, to: Int, part: Float, alpha: Float): Int {
        val k = (part * 256).toInt().coerceIn(0, 256)
        fun of(shift: Int): Int { val f = from shr shift and 255; return (f + (((to shr shift and 255) - f) * k shr 8)) shl shift }
        return ((alpha * 255 + 0.5f).toInt() shl 24) or of(16) or of(8) or of(0)
    }

    /** The colours of the heights from [LOWEST] up, one for every [STEP] metres. */
    private fun tints(colors: List<Pair<Float, Color>>) = IntArray((5000 - LOWEST) / STEP + 1) { tint(colors, (LOWEST + it * STEP).toFloat()).toArgb() }

    /** The ice of Antarctica and Greenland. */
    private fun icy(x: Float, y: Float, h: Float) = y > 75f || (y < -75f && x > -74f && x < -18f && h > 500f)

    private fun tint(colors: List<Pair<Float, Color>>, h: Float): Color {
        val i = colors.indexOfFirst { h < it.first }
        if (i <= 0) return if (i == 0) colors.first().second else colors.last().second
        val (a, ca) = colors[i - 1]
        val (b, cb) = colors[i]
        return lerp(ca, cb, (h - a) / (b - a))
    }

    companion object {
        private val SHADE = Color(0xFF2B1D10)
        private const val LOWEST = -440
        private const val STEP = 10
        val ICE = Color(0xFFF6F9FA)
        val DARK_ICE = Color(0xFF59646B)
        /** Over how many degrees each grid fades out at its edges, and how much steeper than they are its slopes are lit. */
        private val SOFT = listOf(0.001f, 2f, 0.15f, 0.02f)
        private val STEEP = listOf(16f, 7f, 4f, 2.4f)
        private val LIGHT = listOf(
            -430f to Color(0xFFD5DFBE), 0f to Color(0xFFEDEBD6), 250f to Color(0xFFF5F0E3), 800f to Color(0xFFEFE2C6),
            1500f to Color(0xFFE2CDA8), 2500f to Color(0xFFD0B690), 3500f to Color(0xFFD9CDBF), 5000f to Color(0xFFF7F4F0),
        )
        private val DARK = listOf(
            -430f to Color(0xFF26332B), 0f to Color(0xFF282C26), 250f to Color(0xFF2A2B26), 800f to Color(0xFF38342A),
            1500f to Color(0xFF453C2E), 2500f to Color(0xFF554936), 3500f to Color(0xFF665D50), 5000f to Color(0xFF8C867D),
        )
    }
}

/** A line over the earth, from one distance along [way] to another. */
private fun MapSight.over(way: Way, from: Float, to: Float, step: Float): Path {
    val path = Path()
    var d = from
    var drawing = false
    while (true) {
        val x = way.x(d)
        val y = way.y(d)
        if (shows(x, y, 2 * step)) {
            val p = screen(x, y)
            if (drawing) path.lineTo(p.x, p.y) else path.moveTo(p.x, p.y)
            drawing = true
        } else drawing = false
        if (d >= to) return path
        d = min(d + step, to)
    }
}

/** The outline of a land on the screen, following the curve of the earth. */
internal fun MapSight.around(ring: MapLine) = Path().apply {
    val p = ring.points
    var ax = p[p.size - 2]
    var ay = p[p.size - 1]
    for (i in p.indices step 2) {
        val steps = ceil(max(abs(p[i] - ax), abs(p[i + 1] - ay)) / if (round > 0f) 2f else 6f).toInt().coerceIn(1, 40)
        for (k in 1..steps) {
            val at = screen(ax + (p[i] - ax) * k / steps, ay + (p[i + 1] - ay) * k / steps)
            if (i == 0 && k == 1) moveTo(at.x, at.y) else lineTo(at.x, at.y)
        }
        ax = p[i]; ay = p[i + 1]
    }
    close()
}

/** An old road, as a row of dots. */
internal fun DrawScope.road(r: OldRoad, sight: MapSight, scale: Float, colors: MapColors) {
    if (!sight.mayShow(r.way.line.box)) return
    val dots = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 2.8.dp.toPx())))
    drawPath(sight.over(r.way, 0f, r.way.length, 6.dp.toPx() / scale), colors.road, 0.8f, dots)
}

/** A journey: solid by land, dashed by sea, with arrows at even distances. */
internal fun DrawScope.route(r: AtlasRoute, sight: MapSight, scale: Float, colors: MapColors, alpha: Float) {
    val color = colors.route(r)
    val step = 5.dp.toPx() / scale
    if (!sight.mayShow(r.way.line.box)) return
    if (alpha > 0.3f) drawPath(sight.over(r.way, 0f, r.way.length, step), colors.land, 0.7f * alpha, Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    for (s in r.way.stretches) drawPath(sight.over(r.way, s.from, s.to, step), color, alpha, wayStroke(2.4f, s.sea))
    val h = 5.4.dp.toPx()
    val gap = 76.dp.toPx() / scale
    // A short way still has one arrow.
    var d = if (r.way.length < gap) r.way.length / 2 else gap / 2
    while (d < r.way.length) {
        if (sight.shows(r.way.x(d), r.way.y(d), 0f)) {
            val a = sight.screen(r.way.x(d - step / 2), r.way.y(d - step / 2))
            val b = sight.screen(r.way.x(d + step / 2), r.way.y(d + step / 2))
            val angle = atan2(b.y - a.y, b.x - a.x)
            fun corner(turn: Float) = Offset((a.x + b.x) / 2 + cos(angle + turn) * h, (a.y + b.y) / 2 + sin(angle + turn) * h)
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

private fun DrawScope.wayStroke(width: Float, sea: Boolean) = Stroke(
    width.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round,
    pathEffect = if (sea) PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), (4 + width).dp.toPx())) else null,
)

/** The part of the way that the traveller has behind them. */
internal fun DrawScope.travelled(player: JourneyPlayer, sight: MapSight, scale: Float, colors: MapColors) {
    val way = player.route.way
    val at = player.at
    if (at <= 0f) return
    val step = 5.dp.toPx() / scale
    val done = way.stretches.filter { it.from < at }
    for (s in done) drawPath(sight.over(way, s.from, min(s.to, at), step), colors.land, 0.8f, wayStroke(6.4f, false))
    for (s in done) drawPath(sight.over(way, s.from, min(s.to, at), step), colors.route(player.route), 1f, wayStroke(3.6f, s.sea))
}
