package org.openinterlinear.bible.data

import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.min
import org.brotli.dec.BrotliInputStream
import org.json.JSONObject

/**
 * How high the Bible lands are, from Rome to Persia, the Holy Land in finer steps, and Jerusalem with its
 * valleys very finely; the rest of the world only roughly. Made by tools/relief/relief.py from GMTED2010 and
 * SRTM of the U.S. Geological Survey and NASA, which are in the public domain, and ETOPO1 of NOAA, which is
 * free for all.
 */
class Relief(private val lands: Grid, private val holy: Grid, private val world: Grid, private val city: Grid) {
    /** From the roughest to the finest. */
    val grids = listOf(world, lands, holy, city)

    /** Heights in metres at the middle of cells, [per] to a degree of map x and y; the first is at [left], [top]. */
    class Grid(val left: Float, val top: Float, val per: Float, val columns: Int, val rows: Int, val heights: ShortArray) {
        val box = MapBox(left, top, left + columns / per, top + rows / per)

        fun at(x: Float, y: Float): Float {
            val c = ((x - left) * per - 0.5f).coerceIn(0f, columns - 1.001f)
            val r = ((y - top) * per - 0.5f).coerceIn(0f, rows - 1.001f)
            val i = c.toInt()
            val j = r.toInt()
            val u = c - i
            val v = r - j
            val k = j * columns + i
            return (heights[k] * (1 - u) + heights[k + 1] * u) * (1 - v) + (heights[k + columns] * (1 - u) + heights[k + columns + 1] * u) * v
        }

        /** 1 well inside this grid, 0 at its edge and beyond, so that nothing ends at a cliff. */
        fun part(x: Float, y: Float, soft: Float): Float =
            (min(min(x - box.left, box.right - x), min(y - box.top, box.bottom - y)) / soft).coerceIn(0f, 1f)
    }

    /** The height at a point of the map, in metres. */
    fun height(x: Float, y: Float): Float {
        val all = lands.part(x, y, 2f)
        val fine = if (all == 0f) 0f else holy.part(x, y, 0.15f)
        var h = if (all == 1f) 0f else world.at(if (x > 180f) x - 360f else if (x < -180f) x + 360f else x, y)
        if (all > 0f && fine < 1f) h += (lands.at(x, y) - h) * all
        if (fine > 0f) h += (holy.at(x, y) - h) * fine
        val near = if (fine == 0f) 0f else detail(x, y)
        return if (near == 0f) h else h + (city.at(x, y) - h) * near
    }

    /** 1 in Jerusalem, where the land is known street by street, 0 outside it. */
    fun detail(x: Float, y: Float): Float = city.part(x, y, 0.03f)
    /** Whether any of [box] is there. */
    fun detailIn(box: MapBox): Boolean = city.box.overlaps(box)

    companion object {
        fun read(from: InputStream): Relief {
            val b = ByteBuffer.wrap(BrotliInputStream(from, 1 shl 16).use { it.readBytes() }).order(ByteOrder.LITTLE_ENDIAN)
            require(b.getInt() == 0x31544748) { "not a file of heights" }
            require(b.getInt() == 4)
            return Relief(grid(b), grid(b), grid(b), grid(b))
        }

        private fun grid(b: ByteBuffer): Grid {
            val left = b.getFloat()
            val top = b.getFloat()
            val per = b.getFloat()
            val columns = b.getInt()
            val rows = b.getInt()
            val metres = b.getFloat()
            val n = columns * rows
            val at = b.position()
            b.position(at + 2 * n)
            // Each step is written as its difference from what the ones to the left and above foretell.
            val q = IntArray(n)
            for (i in 0 until n) {
                val z = (b.get(at + i).toInt() and 255) or ((b.get(at + n + i).toInt() and 255) shl 8)
                val west = if (i % columns > 0) q[i - 1] else 0
                val north = if (i >= columns) q[i - columns] else 0
                val corner = if (i % columns > 0 && i >= columns) q[i - columns - 1] else 0
                val guess = if (corner >= max(west, north)) min(west, north) else if (corner <= min(west, north)) max(west, north) else west + north - corner
                q[i] = guess + if (z and 1 == 0) z shr 1 else -(z shr 1) - 1
            }
            return Grid(left, top, per, columns, rows, ShortArray(n) { (q[it] * metres).toInt().toShort() })
        }
    }
}

/**
 * How hilly a journey is: its [heights] at equal distances along the way (0 at sea), and what each stop
 * took to reach. All of it along the line on the map, which is only about where people went.
 */
class WayHeights(val heights: IntArray, val steps: List<Step>) {
    /** Metres up and down since the stop before, and kilometres by land. */
    class Step(val up: Int, val down: Int, val land: Int)

    val up = steps.sumOf { it.up }
    val down = steps.sumOf { it.down }
    val land = steps.sumOf { it.land }

    companion object {
        /** From tools/relief/ways.py. */
        fun read(json: String): Map<String, WayHeights> {
            val all = JSONObject(json)
            return all.keys().asSequence().associateWith { key ->
                val o = all.getJSONObject(key)
                val h = o.getJSONArray("h")
                val s = o.getJSONArray("steps")
                WayHeights(
                    IntArray(h.length()) { h.getInt(it) },
                    List(s.length()) { i -> s.getJSONArray(i).let { Step(it.getInt(1), it.getInt(2), it.getInt(3)) } },
                )
            }
        }
    }
}
