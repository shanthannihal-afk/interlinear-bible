package org.openinterlinear.bible.data

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.openinterlinear.bible.ui.map.MapCamera

class MapGeometryTest {
    private val square = MapLine(floatArrayOf(0f, 0f, 10f, 0f, 10f, 10f, 0f, 10f))
    private val window = MapBox(0f, 0f, 100f, 100f)

    private fun area(p: FloatArray, n: Int): Float {
        var sum = 0f
        for (i in 0 until n step 2) { val j = (i + 2) % n; sum += p[i] * p[j + 1] - p[j] * p[i + 1] }
        return abs(sum) / 2
    }

    @Test
    fun mercatorGoesThereAndBack() {
        for (lat in listOf(-58.0, 0.0, 31.778, 60.0, 84.0)) assertEquals(lat, Mercator.lat(Mercator.y(lat)), 0.001)
        assertTrue("north is up", Mercator.y(40.0) < Mercator.y(30.0))
        assertTrue(Mercator.y(90.0).isFinite())
    }

    @Test
    fun distances() {
        // Jerusalem to Babylon, and to Rome.
        assertEquals(870.0, Mercator.distanceKm(31.778, 35.235, 32.536, 44.420), 10.0)
        assertEquals(2310.0, Mercator.distanceKm(31.778, 35.235, 41.893, 12.483), 20.0)
        assertEquals(0.0, Mercator.distanceKm(31.0, 35.0, 31.0, 35.0), 0.0)
    }

    @Test
    fun outlinesAreCutToTheWindow() {
        val c = MapClipper()
        // Wholly inside: unchanged.
        c.outline(square, 0f, 0f, 5f, 20f, 20f, window)
        assertEquals(8, c.size)
        assertEquals(2500f, area(c.points, c.size), 0.1f)
        // Half outside on the left, then around the whole window, then away from it.
        c.outline(square, 5f, 0f, 5f, 0f, 20f, window)
        assertEquals(1250f, area(c.points, c.size), 0.1f)
        c.outline(square, 5f, 5f, 1000f, 50f, 50f, window)
        assertEquals(10_000f, area(c.points, c.size), 0.5f)
        for (i in 0 until c.size) assertTrue(c.points[i] in -0.01f..100.01f)
        c.outline(square, 5f, 5f, 5f, 900f, 50f, window)
        assertEquals(0f, area(c.points, c.size), 0.01f)
    }

    @Test
    fun roundedOutlinesStayWithinTheirCorners() {
        val r = MapLine.rounded(floatArrayOf(30f, 20f, 40f, 20f, 40f, 30f, 30f, 30f))
        assertTrue(r.box.left >= 30f && r.box.right <= 40f)
        assertTrue(r.contains(35f, Mercator.y(25.0)))
        assertFalse(r.contains(50f, Mercator.y(25.0)))
    }

    @Test
    fun cameraKeepsThePointUnderTheFingers() {
        val cam = MapCamera(3f).apply { view = IntSize(1080, 1500); show(MapBox.of(30.0, 28.0, 48.0, 38.0)) }
        val at = Offset(300f, 1100f)
        val mx = cam.visible.left + at.x / cam.scale
        val my = cam.visible.top + at.y / cam.scale
        cam.zoomBy(3f, at)
        assertEquals(at.x, cam.screenX(mx), 1f)
        assertEquals(at.y, cam.screenY(my), 1f)
    }

    @Test
    fun cameraNeverLosesTheMap() {
        val cam = MapCamera(3f).apply { view = IntSize(1080, 1500); show(MapBox.of(30.0, 28.0, 48.0, 38.0)) }
        cam.zoomBy(2f, Offset(Float.NaN, Float.NaN))
        assertTrue(cam.x.isFinite() && cam.y.isFinite() && cam.scale.isFinite())
        cam.panBy(Offset(Float.NaN, 4f))
        assertTrue(cam.x.isFinite() && cam.y.isFinite())
        // However hard it is thrown, the middle of the screen stays on the earth.
        repeat(20) { cam.panBy(Offset(-90_000f, 90_000f)) }
        assertTrue(MapBox.WORLD.contains(cam.x, cam.y))
        // All the way out, the whole world is there from edge to edge.
        repeat(20) { cam.zoomBy(0.3f, Offset(0f, 0f)) }
        assertEquals(1080f, MapBox.WORLD.width * cam.scale, 1f)
        assertEquals(0f, cam.screenX(-180f), 1f)
    }

    @Test
    fun `a drawn picture is laid where its places are`() {
        val drawn = MapFrame(35f, -34f, 100f, 500f, 600f, 1000f, 1200f)
        val moved = MapFrame(35.5f, -33.8f, 125f, 300f, 400f, 600f, 800f)
        assertTrue(drawn.covers(moved))
        val k = drawn.enlargedFor(moved)
        assertEquals(1.25f, k, 1e-4f)
        // A point of the picture, stretched and moved, is where the map now shows that place.
        assertEquals(moved.screenX(36f), drawn.leftOn(moved) + drawn.screenX(36f) * k, 0.01f)
        assertEquals(moved.screenY(-33f), drawn.topOn(moved) + drawn.screenY(-33f) * k, 0.01f)
        assertFalse(drawn.covers(MapFrame(41f, -34f, 100f, 300f, 400f, 600f, 800f)))
    }
}
