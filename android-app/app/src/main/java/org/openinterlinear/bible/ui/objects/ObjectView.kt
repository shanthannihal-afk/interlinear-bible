package org.openinterlinear.bible.ui.objects

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.os.Handler
import android.os.HandlerThread
import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import org.openinterlinear.bible.three.Egl
import org.openinterlinear.bible.three.Mesh
import org.openinterlinear.bible.three.Pace
import org.openinterlinear.bible.three.Packed
import org.openinterlinear.bible.three.Shot
import org.openinterlinear.bible.three.Studio

/** What the viewer has on show: filled in by [ObjectView] once the model is read. */
class Loaded3d {
    var mesh by mutableStateOf<Mesh?>(null)
    var person by mutableStateOf<Mesh?>(null)
    /** The first picture is on the screen. */
    var drawn by mutableStateOf(false)
    /** The model or the graphics chip failed; there will be no picture. */
    var broken by mutableStateOf(false)
    var width by mutableStateOf(1)
    var height by mutableStateOf(1)
}

/** Draws on its own thread, and only when something changed. */
private class Painter3d(private val context: Context, private val files: List<File>, private val loaded: Loaded3d) {
    private val thread = HandlerThread("three").apply { start() }
    private val handler = Handler(thread.looper)
    private val next = AtomicReference<Shot?>()
    private var egl: Egl? = null
    private var studio: Studio? = null
    private var ready = false

    init {
        attempt {
            val meshes = files.map { f -> if (f.exists()) f.inputStream().use(Packed::read) else null }
            loaded.person = meshes.getOrNull(1)
            loaded.mesh = requireNotNull(meshes[0])
        }
    }

    private fun attempt(work: () -> Unit) {
        handler.post {
            try {
                if (!loaded.broken) work()
            } catch (_: Exception) {
                loaded.broken = true
            } catch (_: OutOfMemoryError) {
                loaded.broken = true
            }
        }
    }

    /** On a phone with little memory at half its size. */
    private fun photo(file: File): Bitmap? {
        val memory = ActivityManager.MemoryInfo().also { context.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }
        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = if (memory.totalMem < 3_500_000_000L) 2 else 1 })
    }

    fun surface(texture: SurfaceTexture) = attempt {
        val e = egl ?: Egl().also { egl = it }
        e.drawOn(texture)
        if (studio == null) {
            studio = Studio(
                { name -> context.assets.open("three/$name").bufferedReader().use { it.readText() } },
                { context.assets.open("three/room.webp").use(BitmapFactory::decodeStream) },
                { name -> photo(File(files[0].parentFile, "$name.webp")) },
            ).also { it.start() }
        }
        ready = true
        paint(still = true)
    }

    fun surfaceGone() {
        // The surface may go as soon as this returns, so wait until nothing draws on it.
        val gone = java.util.concurrent.CountDownLatch(1)
        handler.post {
            ready = false
            gone.countDown()
        }
        gone.await(500, java.util.concurrent.TimeUnit.MILLISECONDS)
    }

    private var last: Shot? = null

    fun show(shot: Shot) {
        if (next.getAndSet(shot) == null) attempt { paint(still = false) }
    }

    /** Draws once more, in full, when nothing has moved for a moment. */
    private val rest = Runnable { attempt { if (next.get() == null) paint(still = true) } }

    /** The first picture has much to prepare and says nothing about the next ones. */
    private var warm = false

    private fun paint(still: Boolean) {
        next.getAndSet(null)?.let { last = it }
        val shot = last ?: return
        val mesh = loaded.mesh ?: return
        if (!ready) return
        handler.removeCallbacks(rest)
        val scale = if (still) pace.still else pace.moving
        val fine = still || scale == 1f
        val began = System.nanoTime()
        studio?.draw(mesh, loaded.person, shot, loaded.width, loaded.height, scale = scale, fine = fine)
        egl?.show()
        studio?.finish()
        if (warm) pace.took((System.nanoTime() - began) / 1e6f, scale, fine)
        if (!fine) handler.postDelayed(rest, REST) else if (!pace.known) handler.postDelayed(rest, 3 * REST)
        warm = true
        loaded.drawn = true
    }

    fun close() {
        handler.post {
            handler.removeCallbacks(rest)
            ready = false
            runCatching { egl?.close() }
            thread.quitSafely()
        }
    }

    private companion object {
        const val REST = 160L
        /** One for all models: the next one starts as the last one ended. Only the drawing threads use it. */
        val pace = Pace()
    }
}

/**
 * A model from [files] (the object, then a person to compare with) on the whole of [modifier].
 * [shot] is read as state: whenever something in it changes, a new picture is drawn.
 */
@Composable
fun ObjectView(files: List<File>, loaded: Loaded3d, shot: () -> Shot?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val painter = remember(files) { Painter3d(context.applicationContext, files, loaded) }
    DisposableEffect(painter) { onDispose { painter.close() } }
    val latest by rememberUpdatedState(shot)
    LaunchedEffect(painter) { snapshotFlow { latest() }.collect { if (it != null) painter.show(it) } }
    AndroidView(
        factory = { c ->
            TextureView(c).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
                        loaded.width = width
                        loaded.height = height
                        painter.surface(texture)
                    }

                    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) {
                        loaded.width = width
                        loaded.height = height
                    }

                    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
                        painter.surfaceGone()
                        return true
                    }

                    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
                }
            }
        },
        modifier = modifier,
    )
}
