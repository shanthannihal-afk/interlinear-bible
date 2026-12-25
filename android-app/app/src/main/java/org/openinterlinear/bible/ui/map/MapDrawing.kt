package org.openinterlinear.bible.ui.map

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import org.openinterlinear.bible.data.AtlasRoute
import org.openinterlinear.bible.data.MapBox
import org.openinterlinear.bible.data.MapClipper
import org.openinterlinear.bible.data.MapFrame
import org.openinterlinear.bible.data.MapLine
import org.openinterlinear.bible.data.MapWorld

@Immutable
class MapColors(val dark: Boolean, val sea: Color, val land: Color, val coast: Color, val river: Color, val border: Color, val routes: List<Color>) {
    private val tones = if (dark) DARK else LIGHT

    /** The colour of a people's lands, the same in every era. */
    fun tone(name: String) = tones[name] ?: tones.getValue("neighbour")

    fun route(r: AtlasRoute) = routes[(r.tone - 1).coerceIn(0, routes.lastIndex)]

    /** [color] as ink for a name on the land. */
    fun ink(color: Color) = lerp(color, if (dark) Color.White else Color.Black, if (dark) 0.45f else 0.38f)

    private companion object {
        val LIGHT = mapOf(
            "egypt" to Color(0xFFD29A2E), "assyria" to Color(0xFFB0553A), "babylon" to Color(0xFF8464AE),
            "persia" to Color(0xFF2F8C86), "media" to Color(0xFF6C9443), "israel" to Color(0xFF2D5FA8),
            "judah" to Color(0xFF3F96C8), "aram" to Color(0xFFB4713A), "phoenicia" to Color(0xFFB5487B),
            "greece" to Color(0xFF5A68C4), "rome" to Color(0xFFB13B3B), "anatolia" to Color(0xFF8C7648),
            "neighbour" to Color(0xFF82883C), "sheba" to Color(0xFFC27B28),
        )
        val DARK = mapOf(
            "egypt" to Color(0xFFE0B253), "assyria" to Color(0xFFD07A5E), "babylon" to Color(0xFFAB90D2),
            "persia" to Color(0xFF55B3AB), "media" to Color(0xFF93B96B), "israel" to Color(0xFF6E9BE0),
            "judah" to Color(0xFF6FBCE8), "aram" to Color(0xFFD59560), "phoenicia" to Color(0xFFDB7DA8),
            "greece" to Color(0xFF8E9AE8), "rome" to Color(0xFFDA6B6B), "anatolia" to Color(0xFFBBA574),
            "neighbour" to Color(0xFFB3B96A), "sheba" to Color(0xFFE09F52),
        )
    }
}

@Composable
fun mapColors(): MapColors {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return if (dark) MapColors(
        true, sea = Color(0xFF15232D), land = Color(0xFF2A2B26), coast = Color(0xFF5A6A70), river = Color(0xFF3B6F92), border = Color(0xFFB5AD9C),
        routes = listOf(Color(0xFFFF9C88), Color(0xFF9DBBFF), Color(0xFFDDA6F2), Color(0xFF7FD6A8)),
    ) else MapColors(
        false, sea = Color(0xFFCFE1EB), land = Color(0xFFF5F0E3), coast = Color(0xFF93A5AC), river = Color(0xFF86B1CF), border = Color(0xFF6B6354),
        routes = listOf(Color(0xFFB3261E), Color(0xFF1F4FA3), Color(0xFF7A2E93), Color(0xFF18704A)),
    )
}

fun MapFrame.screen(mx: Float, my: Float) = Offset(screenX(mx), screenY(my))

/**
 * Keeps the drawn map (lands, seas, borders, journeys) as a finished picture somewhat larger
 * than the screen, so that moving the map only slides the picture along. It is drawn anew when
 * the map leaves it, zooms well away from it, comes to rest at a new zoom, or shows something else.
 */
class MapPicture(private val layer: GraphicsLayer) {
    private var shows: Any? = null
    private var frame: MapFrame? = null

    init { layer.compositingStrategy = CompositingStrategy.Offscreen }

    /** Draws [content], which is told by [what]; [restingScale] is the zoom at which the map last lay still. */
    fun draw(scope: DrawScope, camera: MapCamera, what: Any, restingScale: Float, content: DrawScope.(MapFrame) -> Unit) = with(scope) {
        val view = camera.frame()
        var f = frame
        val enlarged = f?.enlargedFor(view) ?: 0f
        if (f == null || shows != what || enlarged !in 0.7f..1.5f || (enlarged != 1f && view.scale == restingScale) || !f.covers(view)) {
            f = camera.frame(margin(size.width), margin(size.height))
            // With a density of its own: the shorter record(size) hands the layer this very scope as its
            // density, and the scope then asks itself for it without end.
            layer.record(Density(density, fontScale), layoutDirection, IntSize(f.width.roundToInt(), f.height.roundToInt())) { content(f) }
            frame = f
            shows = what
        }
        val k = f.enlargedFor(view)
        // Whole pixels, or the lines of a sliding map would turn soft.
        val left = f.leftOn(view).let { if (k == 1f) it.roundToInt().toFloat() else it }
        val top = f.topOn(view).let { if (k == 1f) it.roundToInt().toFloat() else it }
        withTransform({ translate(left, top); scale(k, k, Offset.Zero) }) { drawLayer(layer) }
    }

    /** A quarter of the screen on each side, within the largest picture every phone can hold. */
    private fun margin(side: Float) = min(side / 4, (MAX_SIDE - side) / 2).coerceAtLeast(0f).toInt().toFloat()

    private companion object {
        const val MAX_SIDE = 4096f
    }
}

@Composable
fun rememberMapPicture(): MapPicture {
    val layer = rememberGraphicsLayer()
    return remember(layer) { MapPicture(layer) }
}

/**
 * Draws lines and outlines of the map in a [MapFrame]. Keeps its paths between
 * frames, so remember one per map.
 */
class MapPainter {
    private val clipper = MapClipper()
    private val sea = Path()
    private val path = Path()

    private fun DrawScope.window(cam: MapFrame): MapBox {
        // Cut a little outside the picture, so the cut edges are never seen.
        val m = 24.dp.toPx()
        return MapBox(-m, -m, cam.width + m, cam.height + m)
    }

    private fun Path.addOutline(line: MapLine, cam: MapFrame, window: MapBox): Boolean {
        clipper.outline(line, cam.x, cam.y, cam.scale, cam.originX, cam.originY, window)
        val p = clipper.points
        if (clipper.size < 6) return false
        moveTo(p[0], p[1])
        for (i in 2 until clipper.size step 2) lineTo(p[i], p[i + 1])
        close()
        return true
    }

    /** A kingdom's lands; the sea is drawn over them later, so the coast is exact. */
    fun power(scope: DrawScope, rings: List<MapLine>, cam: MapFrame, color: Color, dark: Boolean) = with(scope) {
        val seen = cam.visible
        val window = window(cam)
        path.rewind()
        var any = false
        for (r in rings) if (r.box.overlaps(seen)) any = path.addOutline(r, cam, window) || any
        if (any) {
            drawPath(path, color, alpha = if (dark) 0.36f else 0.32f)
            drawPath(path, color, alpha = 0.9f, style = Stroke(1.6.dp.toPx(), join = StrokeJoin.Round))
        }
    }

    /** The sea, over the land's background and whatever was drawn on it, then lakes and rivers. */
    fun water(scope: DrawScope, world: MapWorld, cam: MapFrame, colors: MapColors) = with(scope) {
        val seen = cam.visible
        val window = window(cam)
        sea.rewind()
        sea.fillType = PathFillType.EvenOdd
        sea.addRect(Rect(window.left - 4, window.top - 4, window.right + 4, window.bottom + 4))
        for (l in world.land) if (l.box.overlaps(seen)) sea.addOutline(l, cam, window)
        for (l in world.seas) if (l.box.overlaps(seen)) sea.addOutline(l, cam, window)
        drawPath(sea, colors.sea)
        drawPath(sea, colors.coast, style = Stroke(1.dp.toPx()))
        val zoom = cam.scale / density
        if (zoom < 5f) return@with // too small to see
        lines(this, world.rivers, cam, colors.river, (zoom / 14f).coerceIn(0.8f, 1.8f))
        path.rewind()
        for (l in world.lakes) if (l.box.overlaps(seen)) path.addOutline(l, cam, window)
        drawPath(path, colors.sea)
        drawPath(path, colors.coast, style = Stroke(0.8.dp.toPx()))
    }

    /** Open lines, [width] in dp. */
    fun lines(scope: DrawScope, lines: List<MapLine>, cam: MapFrame, color: Color, width: Float, alpha: Float = 1f, dashed: Boolean = false) = with(scope) {
        val seen = cam.visible
        path.rewind()
        for (l in lines) if (l.box.overlaps(seen)) path.addLine(l, cam, seen)
        // The round ends of the dashes reach into the gaps.
        val dashes = if (dashed) PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), (4 + width).dp.toPx())) else null
        drawPath(path, color, alpha, Stroke(width.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dashes))
    }

    /** The parts of a line near the screen; pieces off it are left out, and points closer than a pixel. */
    private fun Path.addLine(line: MapLine, cam: MapFrame, seen: MapBox) {
        val p = line.points
        val skip = 1.2f / cam.scale
        var ax = p[0]
        var ay = p[1]
        var drawing = false
        for (i in 2 until p.size step 2) {
            val bx = p[i]
            val by = p[i + 1]
            val last = i == p.size - 2
            if (!last && kotlin.math.abs(bx - ax) + kotlin.math.abs(by - ay) < skip) continue
            if (max(ax, bx) >= seen.left && min(ax, bx) <= seen.right && max(ay, by) >= seen.top && min(ay, by) <= seen.bottom) {
                if (!drawing) moveTo(cam.screenX(ax), cam.screenY(ay))
                lineTo(cam.screenX(bx), cam.screenY(by))
                drawing = true
            } else drawing = false
            ax = bx; ay = by
        }
    }
}

/** Keeps names and marks on a map from covering each other, and names out from under buttons and cards. */
class LabelSpace {
    private val taken = ArrayList<Rect>()
    private val reserved = ArrayList<Rect>()
    private var width = 0f
    private var height = 0f

    /** Starts over on a map of this size, with places where no name may go. */
    fun reset(width: Float, height: Float, vararg keepOut: Rect) {
        this.width = width
        this.height = height
        taken.clear()
        reserved.clear()
        reserved += keepOut
    }

    fun free(r: Rect) = taken.none { it.overlaps(r) }
    fun take(r: Rect) { taken += r }

    /** Takes [r] for a mark if nothing is there yet. */
    fun claim(r: Rect): Boolean = free(r).also { if (it) take(r) }

    /** Whether a name in [r] can be read: all on the map, and not under a button or a card. */
    fun readable(r: Rect) = r.left >= 2f && r.top >= 2f && r.right <= width - 2f && r.bottom <= height - 2f && reserved.none { it.overlaps(r) }
    fun fits(r: Rect) = readable(r) && free(r)
}
