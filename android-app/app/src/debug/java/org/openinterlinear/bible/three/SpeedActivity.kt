package org.openinterlinear.bible.three

import android.app.Activity
import android.graphics.BitmapFactory
import android.graphics.Color
import android.opengl.GLES30
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import android.widget.TextView
import java.io.File
import kotlin.math.sqrt

/**
 * Measures how long this phone needs for one picture of each model it has, while the model turns: in full, and
 * with the savings of [Pace]. `adb logcat -s Speed` shows the milliseconds; tools/three/speed.py does all of it.
 */
class SpeedActivity : Activity() {
    override fun onCreate(saved: Bundle?) {
        super.onCreate(saved)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val told = TextView(this).apply { setPadding(60, 260, 60, 60); textSize = 13f; setTextColor(Color.WHITE); text = "Measuring how fast this phone draws the 3D models.\nPlease leave it like this for a few minutes.\n" }
        setContentView(told)
        fun tell(line: String) {
            Log.i(TAG, line)
            runOnUiThread { told.append("\n$line\n") }
        }
        val width = intent.getIntExtra("width", 1080)
        val height = intent.getIntExtra("height", 2400)
        val outdoors = intent.getBooleanExtra("walk", false)
        val from = File(filesDir, "three")
        Thread {
            try {
                val egl = Egl()
                egl.drawHidden(width, height)
                val studio = Studio(
                    { name -> assets.open("three/$name").bufferedReader().use { it.readText() } }, { assets.open("three/room.webp").use(BitmapFactory::decodeStream) },
                    { name -> File(from, "$name.webp").takeIf(File::exists)?.let { BitmapFactory.decodeFile(it.path) } },
                )
                val start = System.nanoTime()
                studio.start()
                tell("%s, %s, shaders ready after %d ms".format(android.os.Build.MODEL, GLES30.glGetString(GLES30.GL_RENDERER), since(start)))
                for (key in intent.getStringExtra("keys").orEmpty().split(',')) {
                    val read = System.nanoTime()
                    val mesh = File(from, "$key.msh.br").inputStream().use(Packed::read)
                    val reading = since(read)
                    val first = System.nanoTime()
                    draw(studio, mesh, 0f, outdoors, width, height, 1f, true)
                    val line = StringBuilder("%-12s %4dk triangles, read %4d ms, first picture %4d ms; one picture:".format(key, mesh.triangles.capacity() / 3000, reading, since(first)))
                    for ((name, scale, fine) in listOf(Triple("full", 1f, true), Triple("0.8", 0.8f, false), Triple("0.64", 0.64f, false), Triple("0.5", 0.5f, false), Triple("0.4", 0.4f, false))) {
                        val times = (0 until 8).map { i ->
                            val t = System.nanoTime()
                            draw(studio, mesh, i * 4f, outdoors, width, height, scale, fine)
                            (System.nanoTime() - t) / 1e6f
                        }
                        line.append(" %s %.0f".format(name, times.drop(1).sorted()[3]))
                    }
                    tell(line.toString())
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

    private fun since(start: Long) = (System.nanoTime() - start) / 1_000_000

    private fun draw(studio: Studio, mesh: Mesh, turn: Float, outdoors: Boolean, width: Int, height: Int, scale: Float, fine: Boolean) {
        val size = FloatArray(3) { mesh.high[it] - mesh.low[it] }
        val radius = 0.5f * sqrt(size[0] * size[0] + size[1] * size[1] + size[2] * size[2])
        val eye = if (outdoors) orbit(0f, 1.6f, 0f, radius * 1.1f, 28f + turn, 0f, 62f)
        else orbit(0f, size[1] / 2, 0f, distanceFor(radius, 30f, width / height.toFloat()), 28f + turn, 16f, 30f)
        studio.draw(mesh, null, Shot(eye, floatArrayOf(0.62f, 0.56f, 0.46f), outdoors = outdoors, lamps = 28f + turn), width, height, scale = scale, fine = fine)
        studio.finish()
        GLES30.glFinish()
    }

    private companion object {
        const val TAG = "Speed"
    }
}
