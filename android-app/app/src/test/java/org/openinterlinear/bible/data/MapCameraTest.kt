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

    @Test fun `the edge of the world never comes into the screen`() {
        val c = camera()
        c.show(holyLand)
        repeat(200) { c.panBy(Offset(900f, 2000f)) }
        assertTrue(c.screenY(MapBox.WORLD.top) <= 1f && c.screenX(MapBox.WORLD.left) <= 1f)
        repeat(400) { c.panBy(Offset(-900f, -2000f)) }
        // At the foot the card covers the rest.
        assertTrue(c.screenY(MapBox.WORLD.bottom) >= 2099f && c.screenX(MapBox.WORLD.right) >= 1079f)
    }
}
