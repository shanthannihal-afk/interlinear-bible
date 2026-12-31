package org.openinterlinear.bible.three

import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.opengl.EGL14.*
import android.opengl.EGLConfig
import android.opengl.EGLSurface
import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** An OpenGL ES 3 context for the thread that makes it, drawing on a screen or on a hidden picture. */
class Egl {
    private val display = eglGetDisplay(EGL_DEFAULT_DISPLAY)
    private val config: EGLConfig
    private val context: android.opengl.EGLContext
    private var surface: EGLSurface = EGL_NO_SURFACE

    init {
        check(eglInitialize(display, IntArray(1), 0, IntArray(1), 0)) { "no EGL" }
        // Smooth edges where the phone offers them.
        config = listOf(4, 2, 0).firstNotNullOf { samples ->
            val found = arrayOfNulls<EGLConfig>(1)
            val count = IntArray(1)
            eglChooseConfig(
                display,
                intArrayOf(
                    EGL_RENDERABLE_TYPE, ES3, EGL_SURFACE_TYPE, EGL_WINDOW_BIT or EGL_PBUFFER_BIT,
                    EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8, EGL_ALPHA_SIZE, 8, EGL_DEPTH_SIZE, 24,
                    EGL_SAMPLE_BUFFERS, if (samples > 0) 1 else 0, EGL_SAMPLES, samples, EGL_NONE,
                ),
                0, found, 0, 1, count, 0,
            )
            found[0].takeIf { count[0] > 0 }
        }
        context = eglCreateContext(display, config, EGL_NO_CONTEXT, intArrayOf(EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE), 0)
        check(context != EGL_NO_CONTEXT) { "no OpenGL ES 3" }
    }

    fun drawOn(texture: SurfaceTexture) = use(eglCreateWindowSurface(display, config, texture, intArrayOf(EGL_NONE), 0))
    fun drawHidden(width: Int, height: Int) = use(eglCreatePbufferSurface(display, config, intArrayOf(EGL_WIDTH, width, EGL_HEIGHT, height, EGL_NONE), 0))

    private fun use(next: EGLSurface) {
        check(next != EGL_NO_SURFACE && eglMakeCurrent(display, next, next, context)) { "no surface: ${eglGetError()}" }
        if (surface != EGL_NO_SURFACE) eglDestroySurface(display, surface)
        surface = next
    }

    /** Shows what was drawn; false when the screen is gone. */
    fun show(): Boolean = eglSwapBuffers(display, surface)

    /** What was drawn, as a picture. */
    fun picture(width: Int, height: Int): Bitmap {
        val bytes = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
        GLES30.glReadPixels(0, 0, width, height, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, bytes)
        // OpenGL counts rows from the bottom.
        val rows = IntArray(width * height)
        bytes.asIntBuffer().get(rows)
        val flipped = IntArray(rows.size) { i ->
            val p = rows[(height - 1 - i / width) * width + i % width]
            (p and 0xFF00FF00.toInt()) or (p shr 16 and 0xFF) or (p and 0xFF shl 16)
        }
        return Bitmap.createBitmap(flipped, width, height, Bitmap.Config.ARGB_8888)
    }

    fun close() {
        eglMakeCurrent(display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT)
        if (surface != EGL_NO_SURFACE) eglDestroySurface(display, surface)
        eglDestroyContext(display, context)
        surface = EGL_NO_SURFACE
    }

    private companion object {
        /** EGL_OPENGL_ES3_BIT, which EGL14 does not name. */
        const val ES3 = 0x40
    }
}
