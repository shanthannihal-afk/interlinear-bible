package org.openinterlinear.bible.three

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Log
import java.io.File
import kotlin.math.sqrt

/**
 * Draws models to PNG files, for looking at them while they are being made. Models, shaders and the
 * room come from the app's external files folder where they are there, so that a change can be
 * seen without building the app; tools/three/sheet.py does all of it.
 */
class SheetActivity : Activity() {
    override fun onCreate(saved: Bundle?) {
        super.onCreate(saved)
        val dir = requireNotNull(getExternalFilesDir(null))
        val open = { name: String -> File(dir, name).takeIf { it.exists() }?.inputStream() ?: assets.open("three/$name") }
        val size = intent.getIntExtra("size", 512)
        val turns = intent.getIntExtra("turns", 1)
        val f = { name: String, otherwise: Float -> intent.getFloatExtra(name, otherwise) }
        Thread {
            try {
                val egl = Egl()
                egl.drawHidden(size, size)
                val studio = Studio({ open(it).reader().use { r -> r.readText() } }, { open("room.webp").use(BitmapFactory::decodeStream) }, { File(dir, "$it.webp").takeIf(File::exists)?.inputStream()?.use(BitmapFactory::decodeStream) })
                studio.start()
                val person = if (f("person", 0f) > 0) open("person.msh.br").use(Packed::read) else null
                for (key in intent.getStringExtra("keys").orEmpty().split(',')) {
                    val from = System.nanoTime()
                    val mesh = open("$key.msh.br").use(Packed::read)
                    val ready = System.nanoTime()
                    repeat(turns) { t ->
                        studio.draw(mesh, person, shotOf(mesh, person, f, 360f * t / turns), size, size)
                        val picture = egl.picture(size, size)
                        val name = key + intent.getStringExtra("tag").orEmpty() + if (turns > 1) "-$t" else ""
                        File(dir, "$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    }
                    Log.i(TAG, "%s %.2f x %.2f x %.2f m, %d points, %d triangles, %d steps, read in %d ms, drawn in %d ms".format(key, mesh.high[0] - mesh.low[0], mesh.high[1], mesh.high[2] - mesh.low[2],
                        mesh.points.capacity() / Mesh.STRIDE, mesh.triangles.capacity() / 3, mesh.steps, (ready - from) / 1_000_000, (System.nanoTime() - ready) / 1_000_000))
                    studio.forget(mesh)
                }
                egl.close()
                Log.i(TAG, "done")
            } catch (e: Throwable) {
                Log.e(TAG, "failed", e)
            }
            runOnUiThread { finish() }
        }.start()
    }

    private fun shotOf(mesh: Mesh, person: Mesh?, f: (String, Float) -> Float, turn: Float): Shot {
        val size = FloatArray(3) { mesh.high[it] - mesh.low[it] }
        val radius = 0.5f * sqrt(size[0] * size[0] + size[1] * size[1] + size[2] * size[2])
        val fov = 28f
        val yaw = f("yaw", 28f) + turn
        val beside = if (person != null) floatArrayOf(-size[0] / 2 - 0.7f, 0f, size[2] * 0.2f, 0f) else null
        val walk = f("walk", 0f)
        val eye = if (walk > 0) orbit(0f, 1.6f, 0f, walk, yaw, 0f, 70f)
        else orbit(f("x", 0f), size[1] * f("aim", 0.5f), f("z", 0f), distanceFor(radius, fov, 1f) / f("zoom", 1f) * if (beside != null) 1.6f else 1f, yaw, f("pitch", 16f), fov)
        return Shot(eye, floatArrayOf(0.62f, 0.56f, 0.46f), f("opened", 0f), f("built", 1000f), walk > 0, 0f, f("stereo", 0f) > 0, beside, lamps = yaw, night = f("night", 0f), veil = f("veil", 1f))
    }

    private companion object {
        const val TAG = "Sheet"
    }
}
