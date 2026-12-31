package org.openinterlinear.bible.data

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.openinterlinear.bible.ui.map.MapCamera

/** The map fills the screen; what floats over it must never hide what it is showing. */
class MapCameraTest {
    private val holyLand = MapBox(34f, Mercator.y(33.3), 36.5f, Mercator.y(31.0))

    private fun camera() = MapCamera(3f).apply {
        view = IntSize(1080, 2400)
        cover(height = 300, top = 300)
    }

    @Test fun `a place is shown between the buttons and the card`() {
        val c = camera()
        c.show(holyLand)
        val top = c.screen(holyLand.left, holyLand.top)
        val bottom = c.screen(holyLand.right, holyLand.bottom)
        assertTrue("$top", top.y >= 300f && top.x >= 0f)
        assertTrue("$bottom", bottom.y <= 2100f && bottom.x <= 1080f)
        assertEquals(1200f, c.screenY(holyLand.centerY), 1f)
    }

    @Test fun `the map stays where it is when a card opens`() {
        val c = camera()
        c.show(holyLand)
        c.placed = true
        val before = c.screen(35.2f, Mercator.y(31.8))
        c.cover(height = 900)
        val after = c.screen(35.2f, Mercator.y(31.8))
        assertEquals(before.x, after.x, 1f)
        assertEquals(before.y, after.y, 1f)
        assertEquals(300, c.above)
    }

    @Test fun `the edge of a flat map never comes into the screen`() {
        val c = MapCamera(3f, globe = false).apply { view = IntSize(1080, 2400); cover(height = 300, top = 300) }
        c.show(holyLand)
        repeat(200) { c.panBy(Offset(900f, 2000f)) }
        assertTrue(c.screenY(MapBox.WORLD.top) <= 1f && c.screenX(MapBox.WORLD.left) <= 1f)
        repeat(400) { c.panBy(Offset(-900f, -2000f)) }
        // At the foot the card covers the rest.
        assertTrue(c.screenY(MapBox.WORLD.bottom) >= 2099f && c.screenX(MapBox.WORLD.right) >= 1079f)
    }

    private fun globe(x: Float = 35f, lat: Double = 32.0) = camera().apply { placed = true; scale = 0f + 1f; this.x = x; y = Mercator.y(lat); clamp() }

    @Test fun `far out the whole earth is on the screen`() {
        val c = globe()
        assertEquals(1f, c.sight.round, 0f)
        assertTrue(c.sight.sky)
        val edge = c.sight.horizon()
        for (i in edge.indices step 2) {
            assertTrue("${edge[i]}", edge[i] in 40f..1040f)
            assertTrue("${edge[i + 1]}", edge[i + 1] in 300f..2100f)
        }
        // Jerusalem is in front, the middle of the Pacific is not.
        assertEquals(1f, c.sight.front(35.2f, Mercator.y(31.8)), 0f)
        assertEquals(0f, c.sight.front(-145f, Mercator.y(-31.8)), 0f)
        assertEquals("the sky is no place", null, c.sight.map(Offset(5f, 5f)))
    }

    @Test fun `the globe keeps its size wherever it is turned`() {
        val c = globe(lat = 0.0)
        val size = c.sight.radius
        repeat(40) { c.panBy(Offset(0f, 60f)) }
        assertTrue("${Mercator.lat(c.y)}", Mercator.lat(c.y) > 70)
        assertEquals(size, c.sight.radius, size * 0.01f)
        repeat(200) { c.panBy(Offset(0f, 900f)) }
        assertTrue("never over the pole", Mercator.lat(c.y) in 79.0..80.1)
        repeat(400) { c.panBy(Offset(0f, -900f)) }
        assertTrue("nor over the other", Mercator.lat(c.y) in -80.1..-79.0)
        assertEquals(size, c.sight.radius, size * 0.01f)
    }

    @Test fun `the earth goes on round and round`() {
        for (zoom in listOf(1f, 60f)) {
            val c = globe(x = 170f)
            c.scale = maxOf(c.scale, zoom * 3); c.clamp()
            repeat(90) { c.panBy(Offset(-c.scale * 5, 0f)) }
            assertTrue("${c.x}", c.x in -180f..180f)
            assertEquals("once round and a quarter", 170f + 450f - 720f, c.x, 0.5f)
        }
    }

    @Test fun `what is seen at a point of the screen is drawn there`() {
        for (scale in listOf(1f, 9f, 24f, 30f, 40f, 90f, 400f)) for (bearing in listOf(0f, 40f, -130f)) for (lean in listOf(0f, 1f)) {
            val c = globe().apply { this.scale = scale; this.bearing = bearing; this.lean = lean; clamp() }
            for (at in listOf(Offset(540f, 1200f), Offset(420f, 1010f), Offset(700f, 1500f), Offset(300f, 1300f))) {
                val m = c.sight.map(at) ?: error("$scale $bearing $lean: nothing at $at")
                val p = c.screen(m.x, m.y)
                assertEquals("$scale $bearing $lean $at", at.x, p.x, 1.5f)
                assertEquals("$scale $bearing $lean $at", at.y, p.y, 1.5f)
            }
        }
    }

    @Test fun `a pinch keeps the place between the fingers`() {
        for (scale in listOf(12f, 28f, 60f, 300f)) for (bearing in listOf(0f, 75f)) for (lean in listOf(0f, 1f)) {
            val c = globe().apply { this.scale = scale; this.bearing = bearing; this.lean = lean; clamp() }
            val at = Offset(430f, 1340f)
            val m = c.sight.map(at)!!
            repeat(10) { c.zoomBy(1.04f, at); c.turnBy(3f, at) }
            val p = c.screen(m.x, m.y)
            assertEquals("$scale $bearing $lean", at.x, p.x, 12f)
            assertEquals("$scale $bearing $lean", at.y, p.y, 12f)
        }
    }

    @Test fun `turned east, what lies east is at the top`() {
        val c = camera().apply { show(holyLand); bearing = 90f }
        assertTrue(c.screen(c.x + 1, c.y).y < c.screen(c.x, c.y).y - 10)
        assertTrue(c.screen(c.x, c.y - 1).x < c.screen(c.x, c.y).x - 10)
    }

    @Test fun `nonsense from the fingers never loses the map`() {
        val c = globe()
        c.zoomBy(Float.NaN, Offset(500f, 500f)); c.panBy(Offset(Float.NaN, 1f)); c.turnBy(Float.NaN, Offset(500f, 500f)); c.zoomBy(1e9f, Offset(1f, 1f)); c.zoomBy(0f, Offset(1f, 1f))
        assertTrue(listOf(c.x, c.y, c.scale, c.bearing).all { it.isFinite() })
        assertTrue(c.screen(35f, -33f).let { it.x.isFinite() && it.y.isFinite() })
    }

    @Test fun `distances round the earth`() {
        assertEquals(90f, org.openinterlinear.bible.ui.map.MapSight.apart(0f, 0f, 90f, 0f), 0.1f)
        assertEquals(20f, org.openinterlinear.bible.ui.map.MapSight.apart(170f, 0f, -170f, 0f), 0.1f)
        assertEquals(30f, org.openinterlinear.bible.ui.map.MapSight.apart(12f, Mercator.y(10.0), 12f, Mercator.y(40.0)), 0.1f)
    }
}

private fun MapCamera.screenX(mx: Float) = screen(mx, y).x
private fun MapCamera.screenY(my: Float) = screen(x, my).y
