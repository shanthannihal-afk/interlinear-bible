package org.openinterlinear.bible.ui.intro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.MapMarker
import org.openinterlinear.bible.data.MapShape
import org.openinterlinear.bible.data.PlaceRole

/** The area to show at first: the markers, with a margin, and never smaller than about 3°. */
private class Fit(markers: List<MapMarker>) {
    private val lats = markers.map { it.place.lat }.ifEmpty { listOf(31.8) }
    private val lons = markers.map { it.place.lon }.ifEmpty { listOf(35.2) }
    val centerLat = ((lats.min() + lats.max()) / 2).toFloat()
    val centerLon = ((lons.min() + lons.max()) / 2).toFloat()
    val latSpan = (max(lats.max() - lats.min(), 2.0) * 1.35).toFloat()
    val lonSpan = (max(lons.max() - lons.min(), 2.0) * 1.35).toFloat()
    /** Longitude degrees shrink towards the poles; scale them for this latitude. */
    val k = cos(Math.toRadians(centerLat.toDouble())).toFloat()
}

/** The marker's colour: where the book was written, where it is set, or where a find was made. */
@Composable
fun roleColor(roles: Set<PlaceRole>): Color = when {
    PlaceRole.WRITTEN in roles -> MaterialTheme.colorScheme.primary
    PlaceRole.SETTING in roles -> Color(0xFFD9822B)
    else -> MaterialTheme.colorScheme.tertiary
}

@Composable
fun BibleMap(
    shapes: List<MapShape>,
    markers: List<MapMarker>,
    selected: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val sea = if (dark) Color(0xFF16242E) else Color(0xFFD5E5EF)
    val land = if (dark) Color(0xFF2A2D28) else Color(0xFFF3EFE3)
    val coast = if (dark) Color(0xFF4A524B) else Color(0xFFB8B09C)
    val river = if (dark) Color(0xFF2F5774) else Color(0xFF86B1CF)
    val label = colors.onSurface
    val halo = if (dark) Color(0xCC16242E) else Color(0xCCF3EFE3)
    val markerColors = markers.associate { it.place.key to roleColor(it.roles) }

    val fit = remember(markers) { Fit(markers) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember(markers) { mutableFloatStateOf(1f) }
    var pan by remember(markers) { mutableStateOf(Offset.Zero) }
    val measurer = rememberTextMeasurer()

    fun scale() = if (size.width == 0) 1f else min(size.width / (fit.lonSpan * fit.k), size.height / fit.latSpan) * zoom
    fun project(lon: Float, lat: Float): Offset {
        val s = scale()
        return Offset(
            (lon - fit.centerLon) * fit.k * s + size.width / 2f + pan.x,
            (fit.centerLat - lat) * s + size.height / 2f + pan.y,
        )
    }

    val description = stringResource(R.string.intro_map_description, markers.joinToString(", ") { it.place.name })
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(sea)
            .onSizeChanged { size = it }
            .semantics { contentDescription = description }
            .pointerInput(markers) {
                // Two fingers move and zoom the map; one finger is left to scroll the page.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } >= 2) {
                            val centroid = event.calculateCentroid()
                            val newZoom = (zoom * event.calculateZoom()).coerceIn(0.4f, 25f)
                            val center = Offset(size.width / 2f, size.height / 2f)
                            // Keep the point under the fingers in place while zooming.
                            pan = (pan - (centroid - center)) * (newZoom / zoom) + (centroid - center) + event.calculatePan()
                            zoom = newZoom
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(markers) {
                detectTapGestures { tap ->
                    val hit = markers.minByOrNull { m -> (project(m.place.lon.toFloat(), m.place.lat.toFloat()) - tap).getDistance() }
                    if (hit != null && (project(hit.place.lon.toFloat(), hit.place.lat.toFloat()) - tap).getDistance() < 32.dp.toPx()) {
                        onSelect(hit.place.key)
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            for (shape in shapes) {
                val p = shape.points
                if (p.size < 4) continue
                val path = Path()
                val first = project(p[0], p[1])
                path.moveTo(first.x, first.y)
                var i = 2
                while (i < p.size) {
                    val o = project(p[i], p[i + 1])
                    path.lineTo(o.x, o.y)
                    i += 2
                }
                when (shape.kind) {
                    "land" -> {
                        path.close()
                        drawPath(path, land)
                        drawPath(path, coast, style = Stroke(width = 1.dp.toPx()))
                    }
                    "lake" -> {
                        path.close()
                        drawPath(path, sea)
                        drawPath(path, coast, style = Stroke(width = 0.8.dp.toPx()))
                    }
                    else -> drawPath(path, river, style = Stroke(width = 1.4.dp.toPx()))
                }
            }
            // Markers first, labels on top, the selected one last.
            val ordered = markers.sortedBy { it.place.key == selected }
            for (m in ordered) {
                val o = project(m.place.lon.toFloat(), m.place.lat.toFloat())
                val big = m.place.key == selected
                val r = (if (big) 8f else 5.5f).dp.toPx()
                drawCircle(Color.White, r + 2.dp.toPx(), o)
                drawCircle(markerColors.getValue(m.place.key), r, o)
                if (PlaceRole.FIND in m.roles && m.roles.size > 1) {
                    drawCircle(colors.tertiary, r + 4.dp.toPx(), o, style = Stroke(width = 2.dp.toPx()))
                }
            }
            // Labels go right of the marker, else left; one that would cover another is left out
            // (tapping the marker still names it). The selected place, then where it was written, go first.
            val placed = mutableListOf<Rect>()
            val labelled = markers.sortedWith(
                compareByDescending<MapMarker> { it.place.key == selected }
                    .thenByDescending { PlaceRole.WRITTEN in it.roles }
                    .thenByDescending { PlaceRole.SETTING in it.roles },
            )
            for (m in labelled) {
                val o = project(m.place.lon.toFloat(), m.place.lat.toFloat())
                if (o.x < -40 || o.y < -20 || o.x > size.width + 40 || o.y > size.height + 20) continue
                val big = m.place.key == selected
                val text = measurer.measure(
                    m.place.name,
                    TextStyle(fontSize = if (big) 13.sp else 11.sp, fontWeight = if (big) FontWeight.Bold else FontWeight.Medium, color = label),
                )
                val gap = 9.dp.toPx()
                val pad = Offset(3.dp.toPx(), 1.dp.toPx())
                val box = Size(text.size.width + 2 * pad.x, text.size.height + 2 * pad.y)
                val top = o.y - text.size.height / 2f - pad.y
                val sides = listOf(o.x + gap - pad.x, o.x - gap - text.size.width - pad.x)
                    .map { left -> Rect(Offset(left, top), box) }
                    // A side that stays inside the map comes first.
                    .sortedBy { it.left < 0 || it.right > size.width }
                val rect = sides.firstOrNull { r -> placed.none { it.overlaps(r) } }
                    ?: if (big) sides.first() else continue
                placed += rect
                drawRoundRect(halo, rect.topLeft, rect.size, androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
                drawText(text, topLeft = rect.topLeft + pad)
            }
        }
        if (zoom != 1f || pan != Offset.Zero) {
            FilledTonalIconButton(
                onClick = { zoom = 1f; pan = Offset.Zero },
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(36.dp),
                shape = CircleShape,
            ) { Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.intro_map_reset)) }
        }
    }
}
