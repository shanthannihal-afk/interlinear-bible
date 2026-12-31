package org.openinterlinear.bible.three

import java.nio.ByteBuffer
import java.nio.IntBuffer

/** A run of triangles that moves or fades together when the reader looks inside. */
class Part(val first: Int, val count: Int, val lift: FloatArray?, val fades: Boolean, val name: String = "") {
    /** Cloud and fire: one sees through them, and they throw no shadow. */
    val air: Boolean get() = name == CLOUD || name == PILLAR || name == FIRE

    companion object {
        /** The cloud over the people, by day and by night. */
        const val CLOUD = "cloud"
        /** The pillar of cloud, by day. */
        const val PILLAR = "pillar"
        /** The pillar of fire, by night. */
        const val FIRE = "fire"
    }
}

/** How a model's material wears a photo: which one, how it repeats, and how strong its colour, relief and gloss are. */
class Wear(val photo: String, val perMetre: Float, val colour: Float, val relief: Float, val gloss: Float, /** The photo's own mean colour, linear light. */ val mean: FloatArray)

/**
 * A finished model in metres, standing on y = 0: points and triangles as the graphics chip reads
 * them, its two corners, and in how many [steps] it was built.
 */
class Mesh(val points: ByteBuffer, val triangles: IntBuffer, val parts: List<Part>, val low: FloatArray, val high: FloatArray, val steps: Int,
    val wears: List<Wear> = emptyList(),
    /** Where the pillar of fire stands, if there is one: x, z, and the heights of its foot and top. */
    val fire: FloatArray? = null) {
    /** Whether the reader can look inside. */
    val opens: Boolean get() = parts.any { it.lift != null || it.fades }

    companion object {
        /**
         * The bytes of one point: position (3 floats), normal (3 × 10 bits), roughness, pattern,
         * how much light gets there and metal (4 bytes), colour (3 bytes, sRGB), which of [wears] it has on (1 byte, from 1), its place in the
         * material (3 shorts, half millimetres) and the pattern's scale (1 short, 256 = 1), and when
         * it is built: 1.4 is during the second step. Below zero it grows upwards where it stands
         * instead of coming down into its place.
         */
        const val STRIDE = 36
    }
}
