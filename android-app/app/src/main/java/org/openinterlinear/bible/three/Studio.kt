package org.openinterlinear.bible.three

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.opengl.GLES30.*
import android.opengl.GLUtils
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Where the viewer stands and looks, in the world: metres, y up. */
class Eye(val x: Float, val y: Float, val z: Float, /** The 4 × 4 rotation from the world to the viewer. */ val turn: FloatArray, val fov: Float)

/** Everything one picture needs. Angles in degrees. */
class Shot(
    val eye: Eye,
    /** The backdrop's colour, linear light. */
    val back: FloatArray,
    /** 0 closed, 1 opened to look inside. */
    val opened: Float = 0f,
    /** How far the building has come, in steps; above the last step it is finished. */
    val built: Float = 1000f,
    val outdoors: Boolean = false,
    /** Where the object stands, for a small one that is shown on a table. */
    val height: Float = 0f,
    /** Two pictures side by side, for a viewer with lenses. */
    val stereo: Boolean = false,
    /** Beside the object, a person of 1.7 m to compare with: their place on the ground. */
    val person: FloatArray? = null,
    /** What stands there is no person but another object to compare with, which is opened like the first. */
    val pair: Boolean = false,
    /** How far round the lamps of the studio stand; they go with the viewer, as if the object were turned by hand. */
    val lamps: Float = 0f,
    /** 0 by day, 1 by night, when a model that has one shows its pillar of fire. */
    val night: Float = 0f,
    /** How thick the cloud is; less lets one see better what is below it. */
    val veil: Float = 1f,
)

/** The corners of the space that [first] and, moved by [place], [second] take up together. */
fun cornersOf(first: Mesh, second: Mesh, place: FloatArray): Pair<FloatArray, FloatArray> =
    FloatArray(3) { min(first.low[it], second.low[it] + place[it]) } to FloatArray(3) { max(first.high[it], second.high[it] + place[it]) }

/**
 * Draws models with OpenGL ES 3. Belongs to one thread with a current context. The grain of wood,
 * the barbs of a feather and the like are worked out in the shader, so they stay sharp however near one goes.
 */
class Studio(
    private val read: (String) -> String,
    private val room: () -> Bitmap,
    /** The photo of a material, made by tools/three/tiles.py: colour above, slopes and gloss below; null if it is not here. */
    private val photo: (String) -> Bitmap? = { null },
) {
    /** [photos] are two stacks of pictures: the colours with the gloss, and the slopes; [tiles] and [worn] tell the shader how they are used. */
    private class Loaded(val mesh: Mesh, val array: Int, val buffers: IntArray, val photos: IntArray, val tiles: FloatArray, val worn: FloatArray,
        /** The triangles of each part. */ val runs: Map<Part, List<Run>>)

    /** Triangles that follow each other. Flames are frayed, so their depth is not known beforehand. */
    private class Run(val first: Int, val count: Int, val flames: Boolean)

    private var scene = 0
    private var shadow = 0
    private var back = 0
    private val sun = Shadow(2048)
    private val sky = Shadow(1024)
    private val loaded = HashMap<Mesh, Loaded>()
    private var ground = 0
    private var text = 0
    private var around = 0
    private var shaded: List<Any>? = null
    private var waited = 0
    private val locations = HashMap<Pair<Int, String>, Int>()
    private var lens: Lens? = null
    private var small: Small? = null
    private var sharp = false

    fun start() {
        val vertex = read("scene.vert")
        scene = program(vertex, read("scene.frag"))
        shadow = program(vertex, read("shadow.frag"))
        back = program(read("back.vert"), read("back.frag"))
        sharp = glGetString(GL_EXTENSIONS).orEmpty().contains("texture_filter_anisotropic")
        sun.create()
        sky.create()
        ground = IntArray(1).also { glGenVertexArrays(1, it, 0) }[0]
        text = texture()
        glBindTexture(GL_TEXTURE_2D, text)
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 1, 1, 0, GL_RGBA, GL_UNSIGNED_BYTE, ByteBuffer.allocateDirect(4))
        around = texture()
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT)
        room().let {
            GLUtils.texImage2D(GL_TEXTURE_2D, 0, it, 0)
            it.recycle()
        }
    }

    /**
     * Writes [words] on whatever the model has that is made of a written material: lines apart with
     * `|`, columns with `||`, the first at the left. Hebrew is written in its old letters where the phone has them, if [old].
     */
    fun write(words: String, old: Boolean) {
        val columns = words.split("||").map { it.split('|') }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val high = 1024
        val wide = 768
        val bitmap = Bitmap.createBitmap(wide * columns.size, high, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        for ((c, column) in columns.withIndex()) {
            val lines = if (old && paint.hasGlyph("\uD802\uDD00")) column.map(::oldHebrew) else column
            val step = high * 0.9f / lines.size
            paint.textSize = step * 0.8f
            val widest = lines.maxOf { paint.measureText(it) }
            if (widest > wide * 0.84f) paint.textSize *= wide * 0.84f / widest
            for ((i, line) in lines.withIndex()) canvas.drawText(line, wide * (c + 0.5f), high * 0.05f + step * (i + 0.5f) + paint.textSize * 0.32f, paint)
        }
        glBindTexture(GL_TEXTURE_2D, text)
        GLUtils.texImage2D(GL_TEXTURE_2D, 0, bitmap, 0)
        bitmap.recycle()
    }

    /** The letters as they were written in the days of the kings; final forms did not exist yet. */
    private fun oldHebrew(s: String) = buildString {
        for (c in s) {
            val n = "אבגדהוזחטיכלמנסעפצקרשת".indexOf("ךםןףץ".indexOf(c).let { if (it >= 0) "כמנפצ"[it] else c })
            if (n >= 0) appendCodePoint(0x10900 + n) else append(c)
        }
    }

    /**
     * Draws on a screen [across] by [down]. While something moves on a slow phone, only a part of the points are
     * worked out ([scale] of the width and of the height) and with fewer steps (not [fine]); see [Pace].
     */
    fun draw(mesh: Mesh, person: Mesh?, shot: Shot, across: Int, down: Int, target: Int = 0, scale: Float = 1f, fine: Boolean = true) {
        val width = max(2, (across * scale).toInt())
        val height = max(2, (down * scale).toInt())
        val size = FloatArray(3) { mesh.high[it] - mesh.low[it] }
        var radius = 0.5f * sqrt(size[0] * size[0] + size[1] * size[1] + size[2] * size[2])
        var middle = floatArrayOf(0f, shot.height + size[1] / 2, 0f)
        val place = FloatArray(16).also { Matrix.setIdentityM(it, 0); it[13] = shot.height }
        val beside = shot.person?.takeIf { person != null }?.let { p -> FloatArray(16).also { Matrix.setIdentityM(it, 0); Matrix.translateM(it, 0, p[0], p[1], p[2]); Matrix.rotateM(it, 0, p[3], 0f, 1f, 0f) } }
        if (shot.pair && beside != null && person != null) {
            val (low, high) = cornersOf(mesh, person, requireNotNull(shot.person))
            middle = FloatArray(3) { (low[it] + high[it]) / 2 }
            radius = 0.5f * distance(low[0], low[1], low[2], high)
        } else shot.person?.let { p -> radius = max(radius, sqrt(p[0] * p[0] + p[2] * p[2] + 0.75f) + 0.3f) }
        // The light comes over the viewer's left shoulder; outdoors it is the sun, and stays where it is.
        val a = Math.toRadians(shot.lamps.toDouble()).toFloat()
        val lamps = floatArrayOf(cos(a), sin(a))
        val light = if (shot.outdoors) direction(-0.5f, 0.72f, 0.48f) else direction(-0.52f * lamps[0] + 0.46f * lamps[1], 0.78f, 0.52f * lamps[1] + 0.46f * lamps[0])
        val lift = FloatArray(3)
        val drop = max(size[1] * 0.35f, radius * 0.12f)

        /** With [before] only what is solid, to know its depth; what comes after that need not be written again. */
        fun parts(program: Int, l: Loaded, first: Boolean, before: Boolean = false) {
            glBindVertexArray(l.array)
            glUniform1f(at(program, "uBuilt"), if (first) shot.built else 1000f)
            if (program == scene) dress(l)
            for (p in l.mesh.parts) {
                if (p.air) continue
                val t = if (first || shot.pair) shot.opened else 0f
                for (k in 0..2) lift[k] = (p.lift?.get(k) ?: 0f) * t
                glUniform3fv(at(program, "uLift"), 1, lift, 0)
                val fade = if (p.fades) t else 0f
                if (fade >= 0.999f || before && fade > 0f) continue
                glUniform1f(at(program, "uFade"), fade)
                for (run in l.runs.getValue(p)) {
                    if (before && run.flames) continue
                    if (program == scene) glDepthMask(fade > 0f || run.flames)
                    glDrawElements(GL_TRIANGLES, run.count, GL_UNSIGNED_INT, run.first * 4)
                }
            }
        }

        val own = load(mesh)
        val other = beside?.let { load(requireNotNull(person)) }
        glEnable(GL_DEPTH_TEST)
        glDisable(GL_CULL_FACE)
        glUseProgram(shadow)
        glUniform1f(at(shadow, "uDrop"), drop)
        // Shadows are only drawn again when something moved that casts them.
        val shape = listOf<Any>(mesh, shot.opened, shot.built.coerceAtMost(mesh.steps + 1f), shot.height, shot.person?.toList() ?: 0, radius)
        val same = shaded?.take(shape.size) == shape
        // While a slow phone turns a model, its shadow follows a moment later.
        val later = !fine && same && ++waited < 3
        val maps = listOfNotNull((sun to light).takeIf { shaded != shape + light.toList() && !later }, (sky to direction(0.02f, 1f, 0.03f)).takeIf { !same })
        if (!later) {
            shaded = shape + light.toList()
            waited = 0
        }
        for ((map, from) in maps) {
            map.aim(middle, from, radius * 1.08f)
            glUniformMatrix4fv(at(shadow, "uViewProj"), 1, false, map.matrix, 0)
            glUniformMatrix4fv(at(shadow, "uModel"), 1, false, place, 0)
            parts(shadow, own, true)
            if (other != null) {
                glUniformMatrix4fv(at(shadow, "uModel"), 1, false, beside, 0)
                parts(shadow, other, false)
            }
        }

        val behind = FloatArray(3) { shot.back[it] + (NIGHT[it] - shot.back[it]) * shot.night }
        val screen = when {
            shot.stereo -> (lens ?: Lens().also { it.create(program(read("back.vert"), read("lens.frag"))); lens = it }).also { it.open(width, height) }.frame
            width != across -> (small ?: Small(program(read("back.vert"), read("copy.frag"))).also { small = it }).also { it.open(width, height) }.frame
            else -> target
        }
        glBindFramebuffer(GL_FRAMEBUFFER, screen)
        glViewport(0, 0, width, height)
        glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        val eyes = if (shot.stereo) 2 else 1
        for (e in 0 until eyes) {
            val w = width / eyes
            glViewport(e * w, 0, w, height)
            val view = shot.eye.turn.copyOf()
            // The eyes of a grown person are about 63 mm apart.
            val side = if (eyes == 2) (e - 0.5f) * 0.063f else 0f
            val x = shot.eye.x + side * view[0]
            val y = shot.eye.y + side * view[4]
            val z = shot.eye.z + side * view[8]
            val away = FloatArray(16)
            Matrix.translateM(away, 0, view, 0, -x, -y, -z)
            val far = if (shot.outdoors) 3000f else sqrt(x * x + y * y + z * z) + radius * 60
            val near = if (shot.outdoors) 0.08f else max(0.01f * radius, distance(x, y, z, middle) - radius * 1.6f)
            val lensMatrix = FloatArray(16)
            Matrix.perspectiveM(lensMatrix, 0, shot.eye.fov, w / height.toFloat(), near, far)
            val both = FloatArray(16)
            Matrix.multiplyMM(both, 0, lensMatrix, 0, away, 0)

            glUseProgram(back)
            glDepthMask(false)
            val turnOnly = FloatArray(16)
            Matrix.multiplyMM(turnOnly, 0, lensMatrix, 0, view, 0)
            val ray = FloatArray(16)
            Matrix.invertM(ray, 0, turnOnly, 0)
            glUniformMatrix4fv(at(back, "uRay"), 1, false, ray, 0)
            glUniform1f(at(back, "uOutdoors"), if (shot.outdoors) 1f else 0f)
            glUniform3fv(at(back, "uBack"), 1, behind, 0)
            glUniform1f(at(back, "uNight"), shot.night)
            glUniform3fv(at(back, "uSun"), 1, light, 0)
            glBindVertexArray(ground)
            glDrawArrays(GL_TRIANGLES, 0, 3)
            glDepthMask(true)

            // First only how far away everything is, so that no surface is worked out which another one hides.
            val identity = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
            glColorMask(false, false, false, false)
            glUseProgram(shadow)
            glUniformMatrix4fv(at(shadow, "uViewProj"), 1, false, both, 0)
            glUniformMatrix4fv(at(shadow, "uModel"), 1, false, place, 0)
            parts(shadow, own, true, before = true)
            if (other != null) {
                glUniformMatrix4fv(at(shadow, "uModel"), 1, false, beside, 0)
                parts(shadow, other, false, before = true)
            }
            glUniformMatrix4fv(at(shadow, "uModel"), 1, false, identity, 0)
            glUniform1f(at(shadow, "uFade"), 0f)
            glUniform1f(at(shadow, "uBuilt"), 1000f)
            glUniform3f(at(shadow, "uLift"), 0f, 0f, 0f)
            glBindVertexArray(ground)
            spreadFloor(if (shot.outdoors) 2500f else radius * 50)
            glDrawArrays(GL_TRIANGLE_STRIP, 0, 4)
            glColorMask(true, true, true, true)
            glDepthFunc(GL_LEQUAL)

            glUseProgram(scene)
            glUniform1f(at(scene, "uFine"), if (fine) 1f else 0f)
            glUniform1f(at(scene, "uDrop"), drop)
            glUniformMatrix4fv(at(scene, "uViewProj"), 1, false, both, 0)
            glUniform3f(at(scene, "uEye"), x, y, z)
            glUniform3fv(at(scene, "uSun"), 1, light, 0)
            glUniform2fv(at(scene, "uLamps"), 1, lamps, 0)
            glUniform3fv(at(scene, "uBack"), 1, behind, 0)
            glUniform1f(at(scene, "uNight"), shot.night)
            glUniform1f(at(scene, "uSolid"), 0f)
            (mesh.fire ?: floatArrayOf(0f, 0f, 0f, 1f)).let { f -> glUniform4f(at(scene, "uFire"), f[0], f[2] + (f[3] - f[2]) * 0.4f, f[1], f[3] - f[2]) }
            glUniform1f(at(scene, "uOutdoors"), if (shot.outdoors) 1f else 0f)
            glUniformMatrix4fv(at(scene, "uSunMap"), 1, false, sun.matrix, 0)
            glUniformMatrix4fv(at(scene, "uSkyMap"), 1, false, sky.matrix, 0)
            for ((i, t) in listOf(sun.depth, sky.depth, text, around).withIndex()) {
                glActiveTexture(GL_TEXTURE0 + i)
                glBindTexture(GL_TEXTURE_2D, t)
                glUniform1i(at(scene, listOf("uSunDepth", "uSkyDepth", "uText", "uRoom")[i]), i)
            }
            glActiveTexture(GL_TEXTURE0)

            // The floor, as one big square under everything.
            glDepthMask(false)
            glUniformMatrix4fv(at(scene, "uModel"), 1, false, identity, 0)
            glUniform1f(at(scene, "uSize"), radius)
            glUniform1f(at(scene, "uGround"), 1f)
            dress(own)
            glUniform1f(at(scene, "uFade"), 0f)
            glUniform1f(at(scene, "uBuilt"), 1000f)
            glUniform3f(at(scene, "uLift"), 0f, 0f, 0f)
            glBindVertexArray(ground)
            glDrawArrays(GL_TRIANGLE_STRIP, 0, 4)
            glUniform1f(at(scene, "uGround"), 0f)
            glUniform1f(at(scene, "uSize"), max(size[0], max(size[1], size[2])))
            glUniformMatrix4fv(at(scene, "uModel"), 1, false, place, 0)
            parts(scene, own, true)
            if (other != null) {
                glUniform1f(at(scene, "uSize"), if (shot.pair) other.mesh.let { m -> (0..2).maxOf { m.high[it] - m.low[it] } } else 1.7f)
                glUniformMatrix4fv(at(scene, "uModel"), 1, false, beside, 0)
                parts(scene, other, false)
            }
            glDepthMask(true)
            glDepthFunc(GL_LESS)
            glUniformMatrix4fv(at(scene, "uModel"), 1, false, place, 0)
            air(own, shot)
        }
        glBindVertexArray(0)
        if (shot.stereo) lens?.show(target, across, down) else if (width != across) small?.show(target, across, down)
    }

    /** Waits until the graphics chip has done all it was asked to, at most half a second. */
    fun finish() {
        val done = glFenceSync(GL_SYNC_GPU_COMMANDS_COMPLETE, 0)
        if (done == 0L) return
        glClientWaitSync(done, GL_SYNC_FLUSH_COMMANDS_BIT, 500_000_000L)
        glDeleteSync(done)
    }

    /** Cloud and fire, after all else: first the fire, then the cloud before it. Of each only what lies in front is seen. */
    private fun air(l: Loaded, shot: Shot) {
        fun thick(p: Part) = when (p.name) {
            Part.FIRE -> shot.night
            Part.PILLAR -> (1 - shot.night) * (0.4f + 0.6f * shot.veil)
            else -> shot.veil * (1 - 0.45f * shot.night)
        }
        val seen = l.mesh.parts.filter { it.air && thick(it) > 0.01f }
        if (seen.isEmpty()) return
        glBindVertexArray(l.array)
        glUniform1f(at(scene, "uBuilt"), shot.built)
        glUniform1f(at(scene, "uFade"), 0f)
        glUniform3f(at(scene, "uLift"), 0f, 0f, 0f)
        glEnable(GL_BLEND)
        glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA)
        glDepthFunc(GL_LEQUAL)
        for (some in listOf(seen.filter { it.name == Part.FIRE }, seen.filter { it.name != Part.FIRE })) for (solid in listOf(true, false)) {
            glColorMask(!solid, !solid, !solid, !solid)
            glDepthMask(solid)
            glUniform1f(at(scene, "uSolid"), if (solid) 1f else 0f)
            for (p in some) {
                glUniform1f(at(scene, "uAir"), thick(p))
                glDrawElements(GL_TRIANGLES, p.count, GL_UNSIGNED_INT, p.first * 4)
            }
        }
        glDepthMask(true)
        glDepthFunc(GL_LESS)
        glDisable(GL_BLEND)
    }

    private var floorBuffer = 0
    private var floorReach = 0f

    /** Makes the floor's square [reach] metres wide each way; its vertex array is bound. */
    private fun spreadFloor(reach: Float) {
        if (reach == floorReach) return
        floorReach = reach
        if (floorBuffer == 0) floorBuffer = IntArray(1).also { glGenBuffers(1, it, 0) }[0]
        val data = ByteBuffer.allocateDirect(4 * Mesh.STRIDE).order(ByteOrder.nativeOrder())
        for (i in 0..3) {
            data.position(i * Mesh.STRIDE)
            data.putFloat(if (i % 2 == 0) -reach else reach).putFloat(0f).putFloat(if (i < 2) -reach else reach).putInt(511 shl 10)
        }
        data.position(0)
        glBindBuffer(GL_ARRAY_BUFFER, floorBuffer)
        glBufferData(GL_ARRAY_BUFFER, data.capacity(), data, GL_DYNAMIC_DRAW)
        layout()
    }

    private fun load(mesh: Mesh): Loaded = loaded.getOrPut(mesh) {
        val array = IntArray(1).also { glGenVertexArrays(1, it, 0) }[0]
        val buffers = IntArray(2).also { glGenBuffers(2, it, 0) }
        glBindVertexArray(array)
        glBindBuffer(GL_ARRAY_BUFFER, buffers[0])
        glBufferData(GL_ARRAY_BUFFER, mesh.points.capacity(), mesh.points, GL_STATIC_DRAW)
        layout()
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, buffers[1])
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, mesh.triangles.capacity() * 4, mesh.triangles, GL_STATIC_DRAW)
        glBindVertexArray(0)
        val names = mesh.wears.map { it.photo }.distinct()
        val pictures = names.map { photo(it) }
        val photos = stack(pictures)
        val tiles = FloatArray(4 * MOST)
        val worn = FloatArray(4 * MOST)
        mesh.wears.take(MOST).forEachIndexed { i, w ->
            val layer = names.indexOf(w.photo)
            val here = pictures[layer] != null
            w.mean.copyInto(tiles, 4 * i)
            tiles[4 * i + 3] = w.perMetre
            worn[4 * i] = layer.toFloat()
            worn[4 * i + 1] = if (here) w.colour else 0f
            worn[4 * i + 2] = if (here) w.relief else 0f
            worn[4 * i + 3] = if (here) w.gloss else 0f
        }
        pictures.forEach { it?.recycle() }
        Loaded(mesh, array, buffers, photos, tiles, worn, mesh.parts.associateWith { runs(mesh, it) })
    }

    private fun runs(mesh: Mesh, part: Part): List<Run> {
        fun burns(at: Int) = mesh.points.get(mesh.triangles.get(at) * Mesh.STRIDE + 17).toInt() == FLAME
        val out = ArrayList<Run>()
        val end = part.first + part.count
        var from = part.first
        var burning = part.count > 0 && burns(from)
        for (i in part.first until end step 3) if (burns(i) != burning) {
            out += Run(from, i - from, burning)
            from = i
            burning = !burning
        }
        if (from < end) out += Run(from, end - from, burning)
        return out
    }

    private fun dress(l: Loaded) {
        for ((i, t) in l.photos.withIndex()) {
            glActiveTexture(GL_TEXTURE4 + i)
            glBindTexture(GL_TEXTURE_2D_ARRAY, t)
            glUniform1i(at(scene, if (i == 0) "uPhotos" else "uReliefs"), 4 + i)
        }
        glActiveTexture(GL_TEXTURE0)
        glUniform4fv(at(scene, "uTile"), MOST, l.tiles, 0)
        glUniform4fv(at(scene, "uWear"), MOST, l.worn, 0)
    }

    /** Puts [pictures] on top of each other as two textures. */
    private fun stack(pictures: List<Bitmap?>): IntArray {
        val size = pictures.firstNotNullOfOrNull { it?.width } ?: 1
        val out = IntArray(2)
        glGenTextures(2, out, 0)
        val levels = 32 - Integer.numberOfLeadingZeros(size)
        for ((k, t) in out.withIndex()) {
            glBindTexture(GL_TEXTURE_2D_ARRAY, t)
            glTexStorage3D(GL_TEXTURE_2D_ARRAY, levels, if (k == 0) GL_RGBA8 else GL_RG8, size, size, max(1, pictures.size))
            glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR)
            glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
            glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_WRAP_S, GL_REPEAT)
            glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_WRAP_T, GL_REPEAT)
            if (sharp) glTexParameterf(GL_TEXTURE_2D_ARRAY, 0x84FE, 4f) // TEXTURE_MAX_ANISOTROPY_EXT
        }
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1)
        val n = size * size
        val pixels = IntArray(2 * n)
        val colours = ByteBuffer.allocateDirect(4 * n).order(ByteOrder.LITTLE_ENDIAN)
        val slopes = ByteBuffer.allocateDirect(2 * n)
        val whole = colours.asIntBuffer()
        val row = IntArray(n)
        val pairs = ByteArray(2 * n)
        for ((layer, b) in pictures.withIndex()) {
            if (b == null || b.width != size || b.height != 2 * size) continue
            b.getPixels(pixels, 0, size, 0, 0, size, 2 * size)
            for (i in 0 until n) {
                val c = pixels[i]
                val r = pixels[n + i]
                row[i] = ((c shr 16) and 255) or (c and 0xff00) or ((c and 255) shl 16) or ((r and 255) shl 24)
                pairs[2 * i] = (r shr 16).toByte()
                pairs[2 * i + 1] = (r shr 8).toByte()
            }
            whole.position(0)
            whole.put(row)
            slopes.position(0)
            slopes.put(pairs)
            slopes.position(0)
            glBindTexture(GL_TEXTURE_2D_ARRAY, out[0])
            glTexSubImage3D(GL_TEXTURE_2D_ARRAY, 0, 0, 0, layer, size, size, 1, GL_RGBA, GL_UNSIGNED_BYTE, colours)
            glBindTexture(GL_TEXTURE_2D_ARRAY, out[1])
            glTexSubImage3D(GL_TEXTURE_2D_ARRAY, 0, 0, 0, layer, size, size, 1, GL_RG, GL_UNSIGNED_BYTE, slopes)
        }
        for (t in out) {
            glBindTexture(GL_TEXTURE_2D_ARRAY, t)
            glGenerateMipmap(GL_TEXTURE_2D_ARRAY)
        }
        return out
    }

    /** Lets go of a model's memory. */
    fun forget(mesh: Mesh) {
        val l = loaded.remove(mesh) ?: return
        glDeleteVertexArrays(1, intArrayOf(l.array), 0)
        glDeleteBuffers(2, l.buffers, 0)
        glDeleteTextures(2, l.photos, 0)
    }

    /** How the bytes of a point are read; see [Mesh.STRIDE]. */
    private fun layout() {
        for (i in 0..5) glEnableVertexAttribArray(i)
        glVertexAttribPointer(0, 3, GL_FLOAT, false, Mesh.STRIDE, 0)
        glVertexAttribPointer(1, 4, GL_INT_2_10_10_10_REV, true, Mesh.STRIDE, 12)
        glVertexAttribPointer(2, 4, GL_UNSIGNED_BYTE, true, Mesh.STRIDE, 16)
        glVertexAttribPointer(3, 4, GL_UNSIGNED_BYTE, true, Mesh.STRIDE, 20)
        glVertexAttribPointer(4, 4, GL_SHORT, false, Mesh.STRIDE, 24)
        glVertexAttribPointer(5, 1, GL_FLOAT, false, Mesh.STRIDE, 32)
    }

    private fun at(program: Int, name: String) = locations.getOrPut(program to name) { glGetUniformLocation(program, name) }

    private fun direction(x: Float, y: Float, z: Float): FloatArray {
        val l = sqrt(x * x + y * y + z * z)
        return floatArrayOf(x / l, y / l, z / l)
    }

    private fun distance(x: Float, y: Float, z: Float, p: FloatArray) = sqrt((x - p[0]) * (x - p[0]) + (y - p[1]) * (y - p[1]) + (z - p[2]) * (z - p[2]))

    private fun program(vertex: String, fragment: String): Int {
        val p = glCreateProgram()
        for ((kind, source) in listOf(GL_VERTEX_SHADER to vertex, GL_FRAGMENT_SHADER to fragment)) {
            val s = glCreateShader(kind)
            glShaderSource(s, source)
            glCompileShader(s)
            val ok = IntArray(1)
            glGetShaderiv(s, GL_COMPILE_STATUS, ok, 0)
            check(ok[0] != 0) { "shader: ${glGetShaderInfoLog(s)}" }
            glAttachShader(p, s)
            glDeleteShader(s)
        }
        glLinkProgram(p)
        val ok = IntArray(1)
        glGetProgramiv(p, GL_LINK_STATUS, ok, 0)
        check(ok[0] != 0) { "shaders: ${glGetProgramInfoLog(p)}" }
        return p
    }

    private companion object {
        /** How many worn materials a model may have; the arrays of scene.frag are as long. */
        const val MOST = 24
        /** The pattern of flames in scene.frag. */
        const val FLAME = 10
        /** The backdrop by night, linear light. */
        val NIGHT = floatArrayOf(0.007f, 0.011f, 0.030f)

        fun texture() = IntArray(1).also { glGenTextures(1, it, 0) }[0].also {
            glBindTexture(GL_TEXTURE_2D, it)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)
        }
    }

    /** What a light sees: everything it does not see is in its shadow. */
    private inner class Shadow(private val size: Int) {
        var depth = 0
        private var frame = 0
        val matrix = FloatArray(16)

        fun create() {
            depth = texture()
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_MODE, GL_COMPARE_REF_TO_TEXTURE)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_FUNC, GL_LEQUAL)
            glTexStorage2D(GL_TEXTURE_2D, 1, GL_DEPTH_COMPONENT24, size, size)
            frame = IntArray(1).also { glGenFramebuffers(1, it, 0) }[0]
            glBindFramebuffer(GL_FRAMEBUFFER, frame)
            glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, depth, 0)
            glDrawBuffers(1, intArrayOf(GL_NONE), 0)
            glReadBuffer(GL_NONE)
        }

        fun aim(middle: FloatArray, from: FloatArray, radius: Float) {
            val view = FloatArray(16)
            Matrix.setLookAtM(view, 0, middle[0] + from[0] * radius * 2, middle[1] + from[1] * radius * 2, middle[2] + from[2] * radius * 2,
                middle[0], middle[1], middle[2], 0f, if (from[1] > 0.99f) 0f else 1f, if (from[1] > 0.99f) -1f else 0f)
            val box = FloatArray(16)
            Matrix.orthoM(box, 0, -radius, radius, -radius, radius, radius * 0.5f, radius * 4)
            Matrix.multiplyMM(matrix, 0, box, 0, view, 0)
            glBindFramebuffer(GL_FRAMEBUFFER, frame)
            glViewport(0, 0, size, size)
            glClear(GL_DEPTH_BUFFER_BIT)
        }
    }

    /** A picture with fewer points than the screen, spread over it afterwards. */
    private inner class Small(private val program: Int) {
        var frame = 0
        private var plain = 0
        private var picture = 0
        private var buffers = IntArray(2)
        private var width = 0
        private var height = 0

        fun open(w: Int, h: Int) {
            if (w == width && h == height) return
            width = w
            height = h
            if (frame == 0) {
                val two = IntArray(2).also { glGenFramebuffers(2, it, 0) }
                frame = two[0]
                plain = two[1]
            } else {
                glDeleteTextures(1, intArrayOf(picture), 0)
                glDeleteRenderbuffers(2, buffers, 0)
            }
            picture = texture()
            glTexStorage2D(GL_TEXTURE_2D, 1, GL_RGBA8, w, h)
            glBindFramebuffer(GL_FRAMEBUFFER, plain)
            glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, picture, 0)
            glGenRenderbuffers(2, buffers, 0)
            glBindFramebuffer(GL_FRAMEBUFFER, frame)
            for ((i, kind) in listOf(GL_COLOR_ATTACHMENT0 to GL_RGBA8, GL_DEPTH_ATTACHMENT to GL_DEPTH_COMPONENT24).withIndex()) {
                glBindRenderbuffer(GL_RENDERBUFFER, buffers[i])
                glRenderbufferStorageMultisample(GL_RENDERBUFFER, 4, kind.second, w, h) // OpenGL ES 3 has at least four
                glFramebufferRenderbuffer(GL_FRAMEBUFFER, kind.first, GL_RENDERBUFFER, buffers[i])
            }
        }

        fun show(target: Int, w: Int, h: Int) {
            glBindFramebuffer(GL_READ_FRAMEBUFFER, frame)
            glInvalidateFramebuffer(GL_READ_FRAMEBUFFER, 1, intArrayOf(GL_DEPTH_ATTACHMENT), 0)
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, plain)
            glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, GL_COLOR_BUFFER_BIT, GL_NEAREST)
            glInvalidateFramebuffer(GL_READ_FRAMEBUFFER, 1, intArrayOf(GL_COLOR_ATTACHMENT0), 0)
            glBindFramebuffer(GL_FRAMEBUFFER, target)
            glViewport(0, 0, w, h)
            glDisable(GL_DEPTH_TEST)
            glUseProgram(program)
            glBindTexture(GL_TEXTURE_2D, picture)
            glUniform1i(at(program, "uPicture"), 0)
            glBindVertexArray(ground)
            glDrawArrays(GL_TRIANGLES, 0, 3)
        }
    }

    /** Bends the two pictures so that the lenses of a cardboard viewer make them straight again. */
    private inner class Lens {
        var frame = 0
        private var colour = 0
        private var depth = 0
        private var width = 0
        private var height = 0
        private var program = 0

        fun create(program: Int) {
            this.program = program
            frame = IntArray(1).also { glGenFramebuffers(1, it, 0) }[0]
        }

        fun open(w: Int, h: Int) {
            if (w == width && h == height) return
            width = w
            height = h
            if (colour != 0) glDeleteTextures(1, intArrayOf(colour), 0)
            if (depth != 0) glDeleteRenderbuffers(1, intArrayOf(depth), 0)
            colour = texture()
            glTexStorage2D(GL_TEXTURE_2D, 1, GL_RGBA8, w, h)
            depth = IntArray(1).also { glGenRenderbuffers(1, it, 0) }[0]
            glBindRenderbuffer(GL_RENDERBUFFER, depth)
            glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT24, w, h)
            glBindFramebuffer(GL_FRAMEBUFFER, frame)
            glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, colour, 0)
            glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, depth)
        }

        fun show(target: Int, w: Int, h: Int) {
            glBindFramebuffer(GL_FRAMEBUFFER, target)
            glViewport(0, 0, w, h)
            glDisable(GL_DEPTH_TEST)
            glUseProgram(program)
            glBindTexture(GL_TEXTURE_2D, colour)
            glUniform1i(at(program, "uPicture"), 0)
            glUniform1f(at(program, "uRatio"), w / 2f / h)
            glBindVertexArray(ground)
            glDrawArrays(GL_TRIANGLES, 0, 3)
        }
    }
}

/** An eye that looks at ([x], [y], [z]) from [distance] away, [yaw] round and [pitch] up. */
fun orbit(x: Float, y: Float, z: Float, distance: Float, yaw: Float, pitch: Float, fov: Float): Eye {
    val a = Math.toRadians(yaw.toDouble()).toFloat()
    val b = Math.toRadians(pitch.toDouble()).toFloat()
    val turn = FloatArray(16)
    Matrix.setIdentityM(turn, 0)
    Matrix.rotateM(turn, 0, pitch, 1f, 0f, 0f)
    Matrix.rotateM(turn, 0, -yaw, 0f, 1f, 0f)
    return Eye(x + distance * cos(b) * sin(a), y + distance * sin(b), z + distance * cos(b) * cos(a), turn, fov)
}

/** How far back to stand so that a ball of [radius] fits a picture [ratio] wide for its height. */
fun distanceFor(radius: Float, fov: Float, ratio: Float): Float {
    val half = Math.toRadians(fov / 2.0)
    val narrow = if (ratio < 1) kotlin.math.atan(tan(half) * ratio) else half
    return (radius / sin(narrow)).toFloat()
}
