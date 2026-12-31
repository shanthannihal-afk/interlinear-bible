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
        val cam = MapCamera(3f, globe = false).apply { view = IntSize(1080, 1500); show(MapBox.of(30.0, 28.0, 48.0, 38.0)) }
        val at = Offset(300f, 1100f)
        val mx = cam.visible.left + at.x / cam.scale
        val my = cam.visible.top + at.y / cam.scale
        cam.zoomBy(3f, at)
        assertEquals(at.x, cam.screenX(mx), 1f)
        assertEquals(at.y, cam.screenY(my), 1f)
    }

    @Test
    fun cameraNeverLosesTheMap() {
        val cam = MapCamera(3f, globe = false).apply { view = IntSize(1080, 1500); show(MapBox.of(30.0, 28.0, 48.0, 38.0)) }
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

    /** Three steps east by land, four south by sea, then back north by land. */
    private val way = Way(MapLine(floatArrayOf(0f, 0f, 3f, 0f, 3f, 4f, 3f, 2f)), listOf(1..2))

    @Test
    fun aWayIsMeasuredAlongItsLine() {
        assertEquals(9f, way.length, 0f)
        assertEquals(listOf(0f, 3f, 7f, 9f), List(4) { way.at(it) })
        assertEquals(1.5f to 0f, way.x(1.5f) to way.y(1.5f))
        assertEquals(3f to 3f, way.x(6f) to way.y(6f))
        assertEquals("on the way back", 3f to 3f, way.x(8f) to way.y(8f))
        assertTrue(way.dy(6f) > 0 && way.dy(8f) < 0)
        // Its ends, and beyond them.
        assertEquals(0f to 0f, way.x(-1f) to way.y(-1f))
        assertEquals(3f to 2f, way.x(99f) to way.y(99f))
    }

    @Test
    fun aWayGoesByLandAndBySea() {
        assertEquals(listOf(false, true, false), way.stretches.map { it.sea })
        assertEquals(listOf(0f to 3f, 3f to 7f, 7f to 9f), way.stretches.map { it.from to it.to })
        assertFalse(way.bySea(2.9f)); assertTrue(way.bySea(3f)); assertFalse(way.bySea(9f))
        assertTrue(way.mostlySea(2f, 6f)); assertFalse(way.mostlySea(0f, 4f))
        // A voyage right from the start, to the end.
        val voyage = Way(MapLine(floatArrayOf(0f, 0f, 1f, 0f, 2f, 0f)), listOf(0..2))
        assertEquals(listOf(true), voyage.stretches.map { it.sea })
        assertTrue(voyage.bySea(2f))
    }

    @Test
    fun partOfAWay() {
        assertEquals(listOf(1f, 0f, 3f, 0f, 3f, 1f), way.part(1f, 4f).points.toList())
        assertEquals(MapBox(3f, 1f, 3f, 4f), way.part(4f, 8f).box)
        assertEquals("all of it", 9f, Way(way.part(0f, 9f), emptyList()).length, 0.001f)
        assertEquals(MapBox(1f, 0f, 1f, 0f), way.part(1f, 1f).box)
    }

    @Test
    fun theMapFollowsAJourneyUntilItIsMoved() {
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined)
        val camera = MapCamera(2f, globe = false).apply { view = IntSize(800, 1200); placed = true }
        camera.show(MapBox(30f, -36f, 40f, -30f))
        val before = camera.scale
        // Comfortably in view already: the map stays.
        assertEquals(before, camera.follow(scope, MapBox(32f, -35f, 38f, -31f)), 0f)
        assertEquals(before, camera.scale, 0f)
        camera.free = true
        assertEquals("the reader has moved it", before, camera.follow(scope, MapBox(0f, -36f, 5f, -30f)), 0f)
        // A card at the left moves the middle, not the map.
        val x = camera.screenX(35f)
        camera.cover(0, 300)
        assertEquals(x, camera.screenX(35f), 0.01f)
        assertEquals("between the card and the edge", 550f, camera.screenX(camera.x), 0.01f)
    }
}

private fun MapCamera.screenX(mx: Float) = screen(mx, y).x
private fun MapCamera.screenY(my: Float) = screen(x, my).y
