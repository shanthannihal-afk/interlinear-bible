package org.openinterlinear.bible.ui.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.random.Random
import org.openinterlinear.bible.data.Mercator

/** What is around the globe: space with its stars, the thin air along the edge of the earth, and the shade towards it. */
class MapSky {
    private val stars = Random(7).let { r -> List(170) { Star(r.nextFloat(), r.nextFloat(), 0.5f + r.nextFloat() * r.nextFloat() * 1.3f, 0.35f + 0.6f * r.nextFloat()) } }
    private class Star(val x: Float, val y: Float, val size: Float, val light: Float)
    private var rim = Path()
    private var box = Rect.Zero

    /** Behind the map. Where no sky can be seen, only the ground that shows through until the map is drawn. */
    fun behind(scope: DrawScope, sight: MapSight, colors: MapColors) = with(scope) {
        if (!sight.sky) { drawRect(if (sight.round > 0.5f) colors.sea else colors.land); return@with }
        drawRect(Brush.verticalGradient(0f to SPACE, 0.55f to DUSK, 1f to SPACE))
        val per = 1.6.dp.toPx()
        for (s in stars) {
            // They turn with the earth, but are so far away that they hardly do.
            val x = ((s.x * size.width - sight.x * per) % size.width + size.width) % size.width
            val y = ((s.y * size.height - sight.y * per) % size.height + size.height) % size.height
            drawCircle(Color.White, s.size.dp.toPx(), Offset(x, y), s.light)
        }
        val p = sight.horizon()
        rim = Path().apply {
            moveTo(p[0], p[1])
            for (i in 2 until p.size step 2) lineTo(p[i], p[i + 1])
            close()
        }
        box = rim.getBounds()
        // Many thin layers, so that it seems to thin out evenly.
        for (i in 1..14) drawPath(rim, AIR, 0.045f, Stroke((3 + i * i * 0.22f).dp.toPx(), join = StrokeJoin.Round))
        drawPath(rim, AIR, 0.5f, Stroke(2.dp.toPx()))
        drawPath(rim, colors.sea)
    }

    /** Over the map: its poles, which no flat map reaches, and the shade along the edge of the earth. */
    fun over(scope: DrawScope, sight: MapSight, colors: MapColors) = with(scope) {
        if (sight.round == 0f) return@with
        for ((lat, color) in listOf(85.05 to colors.sea, -85.05 to if (colors.dark) Shading.DARK_ICE else Shading.ICE)) {
            val my = Mercator.y(lat)
            var seen = false
            val ring = Path()
            for (i in 0 until 36) {
                val mx = -180f + i * 10
                if (sight.front(mx, my) > 0f) seen = true
                sight.screen(mx, my).let { if (i == 0) ring.moveTo(it.x, it.y) else ring.lineTo(it.x, it.y) }
            }
            ring.close()
            if (seen) drawPath(ring, color)
        }
        if (!sight.sky) return@with
        val r = maxOf(box.width, box.height) / 2
        drawPath(rim, Brush.radialGradient(
            0f to Color.White.copy(alpha = 0.10f), 0.45f to Color.Transparent, 0.75f to SPACE.copy(alpha = 0.07f), 1f to SPACE.copy(alpha = 0.42f),
            center = box.center - Offset(r * 0.18f, r * 0.22f), radius = r * 1.27f,
        ), sight.round)
    }

    companion object {
        val SPACE = Color(0xFF070B1C)
        private val DUSK = Color(0xFF131B3B)
        private val AIR = Color(0xFF9CD2FF)
    }
}
