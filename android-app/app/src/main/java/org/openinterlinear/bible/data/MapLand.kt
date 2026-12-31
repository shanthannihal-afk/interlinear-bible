package org.openinterlinear.bible.data

import android.content.Context
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** A mountain, sea, river, desert or plain: [kind] is "peak", "sea", "river", "dry", "low", "high" or "town" (what people built); [from] is the zoom its name shows from. */
class LandName(val kind: String, val x: Float, val y: Float, val from: Float, val metres: Int?, private val names: List<String>) {
    fun name(lang: String) = names.inLanguage(lang)
}

/** A main road of old, about where it ran; [eras] are the maps it belongs on. */
class OldRoad(private val eras: Set<String>, val way: Way, private val names: List<String>) {
    fun name(lang: String) = names.inLanguage(lang)
    fun isOf(era: String) = era in eras
}

/** An outline in Jerusalem: its [walls] of today, or the platform of the Temple. */
class TownLine(val walls: Boolean, val ring: MapLine)

private val LANGUAGES = listOf("en", "te", "hi", "ta", "es")
private fun List<String>.inLanguage(lang: String) = getOrNull(LANGUAGES.indexOf(lang)) ?: first()

/** The land under the maps: its hills, what its parts are called, the old roads over it, and how hilly the journeys are. */
class MapLand(
    val relief: Relief, val journeys: Map<String, WayHeights>, val names: List<LandName>, val roads: List<OldRoad>,
    /** How high places are, in metres, rounded; not all of them. */
    val heights: Map<String, Int>,
    val town: List<TownLine>,
) {
    /** The mountain that [place] is, if it is one of those marked with their height. */
    fun peakAt(place: AtlasPlace) = names.firstOrNull { it.kind == "peak" && abs(it.x - place.x) < 0.02f && abs(it.y - place.y) < 0.02f }
}

/** Reads the land from the app's own files, once. */
class LandStore(context: Context) {
    private val assets = context.applicationContext.assets
    private val once = Mutex()
    private var land: MapLand? = null

    suspend fun land(): MapLand = once.withLock {
        land ?: withContext(Dispatchers.Default) {
            coroutineScope {
                val relief = async { assets.open("map/heights.bin.br").use(Relief::read) }
                val ways = WayHeights.read(text("map/ways.json"))
                val o = JSONObject(text("map/land.json"))
                val heights = o.getJSONObject("heights")
                MapLand(
                    relief.await(), ways, o.getJSONArray("names").objects(::name), o.getJSONArray("roads").objects(::road),
                    heights.keys().asSequence().associateWith { heights.getInt(it) },
                    o.getJSONArray("town").objects { TownLine(it.getString("t") == "walls", MapLine.of(it.getJSONArray("line").degrees())) },
                )
            }
        }.also { land = it }
    }

    private fun text(path: String) = assets.open(path).use { it.readBytes().decodeToString() }
    private fun <T> JSONArray.objects(read: (JSONObject) -> T) = List(length()) { read(getJSONObject(it)) }
    private fun JSONArray.strings() = List(length()) { getString(it) }

    private fun name(o: JSONObject) = LandName(
        o.getString("t"), o.getDouble("x").toFloat(), Mercator.y(o.getDouble("y")), o.getDouble("z").toFloat(),
        if (o.has("m")) o.getInt("m") else null, o.getJSONArray("n").strings(),
    )

    private fun road(o: JSONObject): OldRoad {
        return OldRoad(o.getJSONArray("eras").strings().toSet(), Way(MapLine.of(o.getJSONArray("line").degrees()), emptyList()), o.getJSONArray("n").strings())
    }

    private fun JSONArray.degrees() = FloatArray(length()) { getDouble(it).toFloat() }
}
