package org.openinterlinear.bible.three

import org.brotli.dec.BrotliInputStream
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Reads the models that were made in Blender and packed by tools/three/pack.py, which describes the format. */
object Packed {
    /** In a building step the pieces start one after another during this part of it. */
    private const val SPREAD = 0.7f

    private class Chunk(val o: JSONObject) {
        val points = o.getInt("points")
        val corners = o.getInt("triangles") * 3
        val step = o.getInt("step")
        val part: String = o.getString("part")
        val coord = o.getBoolean("coord")
        val low = o.getJSONArray("low").floats()
        val at = o.getJSONArray("at").floats()
        val copies = at.size / 12
        /** The step of every copy, if they do not all come at the same time. */
        private val each = o.optJSONArray("each")
        fun stepOf(copy: Int) = each?.getInt(copy) ?: step
        var firstPoint = 0
        var firstCoord = 0
        var firstLight = 0
        var firstCorner = 0
    }

    fun read(from: InputStream): Mesh = read(BrotliInputStream(from, 1 shl 16).use { it.readBytes() })

    fun read(bytes: ByteArray): Mesh {
        val start = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        require(start.getInt(0) == 0x3248534d) { "not a packed model" }
        val length = start.getInt(4)
        val head = JSONObject(String(bytes, 8, length, Charsets.UTF_8))
        val chunks = head.getJSONArray("chunks").let { a -> List(a.length()) { Chunk(a.getJSONObject(it)) } }
        var n = 0
        var coords = 0
        var lights = 0
        var corners = 0
        for (c in chunks) {
            c.firstPoint = n
            c.firstCoord = coords
            c.firstLight = lights
            c.firstCorner = corners
            n += c.points
            if (c.coord) coords += c.points
            lights += c.points * c.copies
            corners += c.corners
        }
        var at = 8 + length
        fun row(size: Int): IntArray {
            var last = 0
            val low = at
            at += 2 * size
            return IntArray(size) { i ->
                val d = (bytes[low + i].toInt() and 255) or ((bytes[low + size + i].toInt() and 255) shl 8)
                last = (last + ((d ushr 1) xor -(d and 1))) and 0xffff
                last
            }
        }
        val position = Array(3) { row(n) }
        val normal = Array(2) { row(n) }
        val place = Array(3) { row(coords) }
        var last = 0
        val light = ByteArray(lights) { i ->
            val d = bytes[at + i].toInt() and 255
            last = (last + ((d ushr 1) xor -(d and 1))) and 255
            last.toByte()
        }
        at += lights
        val triangle = IntArray(corners) { i -> (bytes[at + i].toInt() and 255) or ((bytes[at + corners + i].toInt() and 255) shl 8) or ((bytes[at + 2 * corners + i].toInt() and 255) shl 16) }
        for (c in chunks) {
            var top = 0
            for (i in c.firstCorner until c.firstCorner + c.corners) triangle[i] = (top - triangle[i]).also { if (it == top) top++ }
        }

        val quantum = head.getDouble("step").toFloat()
        val materials = head.getJSONObject("materials")
        val worn = head.optJSONObject("photos")
        val names = worn?.keys()?.asSequence()?.toList().orEmpty()
        val wears = names.map { requireNotNull(worn).getJSONArray(it) }.map { a ->
            fun f(i: Int) = a.getDouble(i).toFloat()
            Wear(a.getString(0), 1 / f(1), f(2), f(3), f(4), floatArrayOf(f(5), f(6), f(7)))
        }
        val steps = head.getInt("steps")
        val pieces = IntArray(steps).also { for (c in chunks) for (k in 0 until c.copies) it[c.stepOf(k)]++ }
        val laid = IntArray(steps)
        val points = ByteBuffer.allocateDirect(lights * Mesh.STRIDE).order(ByteOrder.nativeOrder())
        val triangles = ByteBuffer.allocateDirect(chunks.sumOf { it.corners * it.copies } * 4).order(ByteOrder.nativeOrder()).asIntBuffer()
        val lifts = head.getJSONObject("lifts")
        val fades = head.getJSONArray("fades").let { a -> List(a.length()) { a.getString(it) } }
        val parts = ArrayList<Part>()
        var written = 0
        var fire: FloatArray? = null
        for ((name, own) in chunks.groupBy { it.part }) {
            val first = triangles.position()
            for (c in own) {
                val m = materials.getJSONArray(c.o.getString("mat"))
                val colour = m.getString(0).toInt(16)
                val surface = byte(m.getDouble(2)) or (m.getInt(3) shl 8) or (byte(m.getDouble(1)) shl 24)
                val photo = (names.indexOf(c.o.getString("mat")) + 1) shl 24
                val scale = (m.getDouble(4) * 256).roundToInt().toShort()
                for (k in 0 until c.copies) {
                    val t = FloatArray(12) { c.at[k * 12 + it] }
                    val step = c.stepOf(k)
                    val built = (step + SPREAD * laid[step]++ / pieces[step]).let { if (c.o.getBoolean("rise")) -it else it }
                    for (i in 0 until c.points) {
                        val p = c.firstPoint + i
                        val x = position[0][p] * quantum + c.low[0]
                        val y = position[1][p] * quantum + c.low[1]
                        val z = position[2][p] * quantum + c.low[2]
                        points.putFloat(t[0] * x + t[1] * y + t[2] * z + t[3])
                        points.putFloat(t[4] * x + t[5] * y + t[6] * z + t[7])
                        points.putFloat(t[8] * x + t[9] * y + t[10] * z + t[11])
                        // The normal was unfolded from an octahedron onto a square.
                        var a = normal[0][p].toShort() / 1023f
                        var b = normal[1][p].toShort() / 1023f
                        val up = 1 - abs(a) - abs(b)
                        if (up < 0) {
                            val f = (1 - abs(b)) * if (a >= 0) 1 else -1
                            b = (1 - abs(a)) * if (b >= 0) 1 else -1
                            a = f
                        }
                        val u = t[0] * a + t[1] * b + t[2] * up
                        val v = t[4] * a + t[5] * b + t[6] * up
                        val w = t[8] * a + t[9] * b + t[10] * up
                        val s = 511 / sqrt(u * u + v * v + w * w)
                        points.putInt(((u * s).roundToInt() and 1023) or (((v * s).roundToInt() and 1023) shl 10) or (((w * s).roundToInt() and 1023) shl 20))
                        points.putInt(surface or ((light[c.firstLight + k * c.points + i].toInt() and 255) shl 16))
                        points.putInt((colour shr 16) or (colour and 0xff00) or ((colour and 255) shl 16) or photo)
                        for (q in 0..2) points.putShort(if (c.coord) place[q][c.firstCoord + i].toShort() else 0)
                        points.putShort(scale)
                        points.putFloat(built)
                    }
                    if (name == Part.FIRE) {
                        fun middle(k: Int) = (0 until c.points).let { all -> (all.minOf { position[k][c.firstPoint + it] } + all.maxOf { position[k][c.firstPoint + it] }) / 2f * quantum + c.low[k] }
                        fire = floatArrayOf(middle(0), middle(2), c.low[1], 2 * middle(1) - c.low[1])
                    }
                    for (i in c.firstCorner until c.firstCorner + c.corners) triangles.put(written + triangle[i])
                    written += c.points
                }
            }
            parts += Part(first, triangles.position() - first, lifts.optJSONArray(name)?.floats(), name in fades, name)
        }
        points.position(0)
        triangles.position(0)
        return Mesh(points, triangles, parts, head.getJSONArray("low").floats(), head.getJSONArray("high").floats(), steps, wears, fire)
    }

    private fun byte(x: Double) = (x * 255).roundToInt()

    private fun JSONArray.floats() = FloatArray(length()) { getDouble(it).toFloat() }
}
