package org.openinterlinear.bible.ui.map

import android.graphics.Bitmap
import android.graphics.Paint
import android.os.Process
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.openinterlinear.bible.data.MapBox
import org.openinterlinear.bible.data.MapFrame
import org.openinterlinear.bible.data.Relief

/**
 * The drawn map (lands, hills, seas, borders) in square pictures, each half as wide as those of the level before,
 * so that there is always as much detail as can be seen and no more. They are drawn in the background as they come
 * into view and laid over the globe, or the hills; until one is ready, the coarser one it is a part of takes its place.
 * [thrifty]: with less detail, for a phone with little memory.
 */
class MapTiles(private val density: Float, private val relief: Relief, private val thrifty: Boolean) {
    /** What the pictures show; when it changes, the old ones stay until the new ones are ready. */
    private class Tile(val what: Any, val quarter: Int, val bitmap: Bitmap, val smooth: MapNet, val hills: MapNet?) { var used = 0 }

    /** Which tile: its [level], and its [column] and [row] counted from the north-west of the world. */
    private data class Spot(val level: Int, val column: Int, val row: Int) {
        val degrees get() = WIDEST / (1 shl level)
        val left get() = -180 + degrees * column
        val top get() = -180 + degrees * row
        val whole get() = Spot(level - 1, column shr 1, row shr 1)
    }

    private val tiles = HashMap<Spot, Tile>()
    private val making = HashSet<Spot>()
    private var wanted: List<Spot> = emptyList()
    private var what: Any = Unit
    private var quarter = 0
    private var turn = 0
    /** When the map was last seen from somewhere else, and from where. */
    private var moved = 0L
    private var from = Triple(0f, 0f, 0f)
    private val more = Channel<Unit>(Channel.CONFLATED)
    /** Counts the pictures made, so that the map is drawn again when there is a new one. */
    private var made by mutableIntStateOf(0)

    private val laid = HashMap<Int, FloatArray>()
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    /** Pictures kept, a megabyte each: two or three times as many as are seen at once. */
    private val most = if (thrifty) 48 else 100
    /** Two threads that give way to the one that moves the map. */
    private val drawing = Executors.newFixedThreadPool(2) { work -> Thread({ Process.setThreadPriority(GIVES_WAY); work.run() }, "map tiles").apply { isDaemon = true } }.asCoroutineDispatcher()

    /** Draws the pictures that are asked for, [content] on each, as long as this runs. Two at a time, so that the phone has room for the rest. */
    suspend fun make(content: DrawScope.(MapFrame, MapPainter) -> Unit) = coroutineScope {
        making.clear()
        repeat(2) { worker(content, helps = it > 0) }
        more.trySend(Unit)
    }

    /** One that only [helps] rests while the map is moving. */
    private fun CoroutineScope.worker(content: DrawScope.(MapFrame, MapPainter) -> Unit, helps: Boolean) = launch {
        val painter = MapPainter()
        for (x in more) while (true) {
            while (helps && System.nanoTime() - moved < REST) delay(40)
            val spot = wanted.firstOrNull { it !in making && !upToDate(it) } ?: break
            // There is work for the other one too.
            more.trySend(Unit)
            making += spot
            val about = what
            val side = quarter
            try {
                val tile = withContext(drawing) { tile(spot, about, side, picture(spot, side) { content(it, painter) }) }
                tiles[spot] = tile.also { it.used = turn }
                made++
            } finally { making -= spot }
        }
    }

    private fun upToDate(spot: Spot) = tiles[spot]?.let { it.what == what && it.quarter == quarter } == true

    private fun picture(spot: Spot, quarter: Int, content: DrawScope.(MapFrame) -> Unit): Bitmap {
        val image = ImageBitmap(SIDE, SIDE)
        val side = SIDE.toFloat()
        val frame = MapFrame(spot.left + spot.degrees / 2, spot.top + spot.degrees / 2, side / spot.degrees, side / 2, side / 2, side, side)
        CanvasDrawScope().draw(Density(density * 1.1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(image), Size(side, side)) {
            rotate(-90f * quarter, Offset(side / 2, side / 2)) { content(frame) }
        }
        // It goes into the graphics chip's own memory from here: sending it while the map is being drawn would make the map stumble.
        val drawn = image.asAndroidBitmap()
        return drawn.copy(Bitmap.Config.HARDWARE, false) ?: drawn
    }

    private fun tile(spot: Spot, what: Any, quarter: Int, bitmap: Bitmap): Tile {
        val hills = MapNet(spot.left, spot.top, spot.degrees, FINE, quarter, relief).takeIf { net -> net.heights!!.any { it != 0f } }
        return Tile(what, quarter, bitmap, MapNet(spot.left, spot.top, spot.degrees, COARSE, quarter, null), hills)
    }

    /**
     * Lays the pictures over the earth as [sight] shows it. [what]: what they have to show. [turned]: the direction (radians) at the top.
     * [ahead]: how it will be seen soon; what is needed then is made before what only passes by.
     */
    fun draw(scope: DrawScope, sight: MapSight, what: Any, turned: Float, ahead: MapSight? = null) {
        made // drawn again when there is a new picture
        turn++
        this.what = what
        Triple(sight.x, sight.y, sight.scale).let { if (it != from) { from = it; moved = System.nanoTime() } }
        quarter = Math.floorMod((turned / (Math.PI / 2)).roundToInt(), 4)

        val seen = ArrayList<Spot>()
        for (row in 0 until 8) for (column in 0 until 8) search(Spot(0, column, row), sight, scope.size, seen)

        val x = sight.x
        val y = sight.y
        fun far(s: Spot) = MapSight.apart(x, y, s.left + s.degrees / 2, s.top + s.degrees / 2)
        val ready = ArrayList<Pair<Spot, Tile>>()
        val instead = HashMap<Spot, Tile>()
        val finer = HashMap<Spot, Tile>()
        val asked = ArrayList<Spot>()
        for (s in seen) {
            val t = tiles[s]
            if (t != null) ready += s to t
            if (t == null || !upToDate(s)) asked += s
            if (t != null) continue
            var whole = s
            while (whole.level > 0 && whole !in tiles) whole = whole.whole
            tiles[whole]?.let { instead[whole] = it }
            // After zooming out, the finer ones are still there.
            for (k in 0..3) Spot(s.level + 1, s.column * 2 + k % 2, s.row * 2 + k / 2).let { part -> tiles[part]?.let { finer[part] = it } }
        }
        // First something for every part of the screen, then the detail from the middle outwards.
        val bare = seen.filter { s -> s !in tiles && instead.keys.none { it.level < s.level && s.column shr (s.level - it.level) == it.column && s.row shr (s.level - it.level) == it.row } }
        fun coarse(of: List<Spot>) = of.mapTo(LinkedHashSet()) { s -> (max(0, s.level - 2)).let { Spot(it, s.column shr (s.level - it), s.row shr (s.level - it)) } }
        fun rough(of: List<Spot>) = coarse(of).filterNot(::upToDate)
        // The coarse ones under what is seen stay, to stand in when the map moves on.
        for (s in coarse(seen)) tiles[s]?.used = turn
        val soon = ArrayList<Spot>()
        if (ahead != null) {
            for (row in 0 until 8) for (column in 0 until 8) search(Spot(0, column, row), ahead, scope.size, soon)
            soon.sortBy { MapSight.apart(ahead.x, ahead.y, it.left + it.degrees / 2, it.top + it.degrees / 2) }
            for (s in soon) tiles[s]?.used = turn
        }
        for (s in BASE) tiles[s]?.used = turn
        wanted = rough(soon) + soon.filterNot(::upToDate) + rough(bare).sortedBy(::far) + asked.sortedBy(::far) + BASE.filterNot(::upToDate)
        if (wanted.isNotEmpty()) more.trySend(Unit)

        // What is farther from the eye first, so that what is nearer hides it.
        val order = compareByDescending<Pair<Spot, Tile>> { (s, _) -> 1 / sight.nearness(s.left + s.degrees / 2, s.top + s.degrees / 2) }
        for ((_, t) in instead.toList().sortedWith(order)) lay(scope, t, sight)
        for ((_, t) in finer.toList().sortedWith(order)) lay(scope, t, sight)
        for ((_, t) in ready.sortedWith(order)) lay(scope, t, sight)
        if (tiles.size > most) forget()
    }

    /** Finds the tiles in view under [s], as fine as the screen can show. */
    private fun search(s: Spot, sight: MapSight, screen: Size, out: ArrayList<Spot>) {
        val d = s.degrees
        // On level land the far side of the world is out of sight, and one there would seem to reach all across the map.
        if (sight.round == 0f && abs(sight.turn(s.left + d / 2 - sight.x)) + d / 2 >= 180f) return
        var l = Float.MAX_VALUE; var t = Float.MAX_VALUE; var r = -Float.MAX_VALUE; var b = -Float.MAX_VALUE
        var hidden = sight.round > 0f
        for (j in 0..2) for (i in 0..2) {
            val mx = s.left + d * i / 2
            val my = s.top + d * j / 2
            if (hidden && sight.front(mx, my) > 0f) hidden = false
            val p = sight.screen(mx, my)
            l = min(l, p.x); r = max(r, p.x); t = min(t, p.y); b = max(b, p.y)
        }
        // A wide one bulges between the points that were tried, and hills reach up into the screen from below it.
        val spare = (r - l + b - t) * 0.03f
        if (hidden || l > screen.width + spare || r < -spare || t > screen.height + spare + (if (sight.hilly) 40 * density else 0f) || b < -spare) return
        // The place in it that is nearest to the middle, where it has to be sharpest.
        val nx = (sight.x + sight.turn(s.left + d / 2 - sight.x)).let { middle -> sight.x.coerceIn(middle - d / 2, middle + d / 2) }
        val ny = sight.y.coerceIn(s.top, s.top + d)
        val needed = sight.scale * min(sight.nearness(nx, ny), 1.3f) * if (thrifty) 0.5f else 0.8f
        if (SIDE / d >= needed || s.level >= FINEST && !(s.level < CITY && relief.detailIn(MapBox(s.left, s.top, s.left + d, s.top + d)))) { out += s; return }
        for (j in 0..1) for (i in 0..1) search(Spot(s.level + 1, s.column * 2 + i, s.row * 2 + j), sight, screen, out)
    }

    private fun lay(scope: DrawScope, t: Tile, sight: MapSight) {
        t.used = turn
        val net = if (sight.hilly) t.hills ?: t.smooth else t.smooth
        val n = net.size
        val out = laid.getOrPut(n) { FloatArray(2 * (n + 1) * (n + 1)) }
        net.turnTo(sight)
        sight.lay(net, out)
        scope.drawContext.canvas.nativeCanvas.drawBitmapMesh(t.bitmap, n, n, out, 0, null, 0, paint)
    }

    /** Lets go of the pictures that have been out of view the longest. */
    private fun forget() {
        val idle = tiles.entries.filter { it.value.used < turn }.sortedBy { it.value.used }
        for (e in idle.take(tiles.size - most + 8)) tiles.remove(e.key)
    }

    private companion object {
        /** The world is 8 × 8 tiles of the first level, this many degrees wide. */
        const val WIDEST = 45f
        const val GIVES_WAY = 6
        /** The map is at rest when it has not moved for this long (ns). */
        const val REST = 150_000_000L
        const val SIDE = 512
        const val FINEST = 8
        /** The same in Jerusalem, whose hills are known much more finely. */
        const val CITY = 12
        /** The lands of the Bible from Spain to India, rather coarse: always kept, so that there is something wherever the map flies. */
        val BASE = (0 until 5).flatMap { i -> (0 until 3).map { j -> Spot(1, 7 + i, 5 + j) } }
        /** Meshes across a tile: with hills, and without. */
        const val FINE = 20
        const val COARSE = 12
    }
}
