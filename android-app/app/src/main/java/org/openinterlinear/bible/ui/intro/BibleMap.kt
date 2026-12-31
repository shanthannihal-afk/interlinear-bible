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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.MapBox
import org.openinterlinear.bible.data.MapMarker
import org.openinterlinear.bible.data.MapWorld
import org.openinterlinear.bible.data.Mercator
import org.openinterlinear.bible.data.PlaceRole
import org.openinterlinear.bible.ui.map.MapCamera
import org.openinterlinear.bible.ui.map.MapPainter
import org.openinterlinear.bible.ui.map.mapColors

/** The area to show at first: the markers, with a margin, and never smaller than about 3°. */
private fun fit(markers: List<MapMarker>): MapBox {
    val lats = markers.map { it.place.lat }.ifEmpty { listOf(31.8) }
    val lons = markers.map { it.place.lon }.ifEmpty { listOf(35.2) }
    val lat = (lats.min() + lats.max()) / 2
    val lon = (lons.min() + lons.max()) / 2
    val halfLat = max(lats.max() - lats.min(), 2.0) * 0.6
    val halfLon = max(lons.max() - lons.min(), 2.0) * 0.6
    return MapBox.of(lon - halfLon, lat - halfLat, lon + halfLon, lat + halfLat)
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
    world: MapWorld?,
    markers: List<MapMarker>,
    selected: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val map = mapColors()
    val markerColors = markers.associate { it.place.key to roleColor(it.roles) }
    val halo = map.land.copy(alpha = 0.8f)

    val density = LocalDensity.current.density
    val camera = remember(markers) { MapCamera(density, globe = false) }
    val painter = remember { MapPainter() }
    val home = remember(markers) { fit(markers) }
    var moved by remember(markers) { mutableStateOf(false) }
    val measurer = rememberTextMeasurer()
    fun at(m: MapMarker) = camera.screen(m.place.lon.toFloat(), Mercator.y(m.place.lat))

    val description = stringResource(R.string.intro_map_description, markers.joinToString(", ") { it.place.name })
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(map.sea)
            .onSizeChanged {
                camera.view = it
                if (!moved) camera.show(home) else camera.clamp()
            }
            .semantics { contentDescription = description }
            .pointerInput(markers) {
                // Two fingers move and zoom the map; one finger is left to scroll the page.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } >= 2) {
                            val centroid = event.calculateCentroid()
                            if (centroid.isSpecified) camera.zoomBy(event.calculateZoom(), centroid)
                            camera.panBy(event.calculatePan())
                            moved = true
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(markers) {
                detectTapGestures { tap ->
                    val hit = markers.minByOrNull { m -> (at(m) - tap).getDistance() }
                    if (hit != null && (at(hit) - tap).getDistance() < 32.dp.toPx()) onSelect(hit.place.key)
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(map.land)
            world?.let { painter.water(this, it, camera.frame(), map) }
            // Markers first, labels on top, the selected one last.
            val ordered = markers.sortedBy { it.place.key == selected }
            for (m in ordered) {
                val o = at(m)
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
                val o = at(m)
                if (o.x < -40 || o.y < -20 || o.x > size.width + 40 || o.y > size.height + 20) continue
                val big = m.place.key == selected
                val text = measurer.measure(
                    m.place.name,
                    TextStyle(fontSize = if (big) 13.sp else 11.sp, fontWeight = if (big) FontWeight.Bold else FontWeight.Medium, color = colors.onSurface),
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
        if (moved) {
            FilledTonalIconButton(
                onClick = { moved = false; camera.show(home) },
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(36.dp),
                shape = CircleShape,
            ) { Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.intro_map_reset)) }
        }
    }
}
