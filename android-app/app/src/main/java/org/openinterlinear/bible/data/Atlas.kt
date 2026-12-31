package org.openinterlinear.bible.data

/** "Maps, then and now": one map for each era of Bible history, all over the same world. */
class Atlas(
    val maps: List<AtlasMap>,
    val places: Map<String, AtlasPlace>,
    val countries: List<Country>,
    /** True when the texts are in English because the reader's language has no translation yet. */
    val inEnglish: Boolean,
    val translation: String?,
) {
    /** The first map that shows [place]. */
    fun mapOf(place: AtlasPlace) = maps.firstOrNull { m -> m.landmarks.any { it.place == place } } ?: maps.firstOrNull { m -> m.spots.any { it.place == place } }
        ?: maps.first { m -> m.routes.any { r -> r.steps.any { it.place == place } } || m.era.key == "jesus" }
}

/** The world of one era, as it was at one moment ([moment], "About 1250 BC"). */
class AtlasMap(
    val era: Era,
    val moment: String,
    val caption: String,
    /** The part of the world to open at. */
    val home: MapBox,
    val powers: List<AtlasPower>,
    val peoples: List<AtlasPeople>,
    /** The era's places, the most important first; [AtlasSpot.main] ones are named when zoomed out. */
    val spots: List<AtlasSpot>,
    /** What people of the time named, or where something happened; some of them are among the [spots]. */
    val landmarks: List<AtlasLandmark>,
    val routes: List<AtlasRoute>,
    val elsewhere: List<AtlasEvent>,
) {
    /** The landmarks that are shown closer in, besides the [spots], the most important first. */
    val closer = landmarks.filter { l -> spots.none { it.place == l.place } }.sortedByDescending { it.main }
}

/** A kingdom or empire: its outline (approximate), the colour of its people, and where its name goes. */
class AtlasPower(val name: String, val tone: String, val x: Float, val y: Float, val rings: List<MapLine>) {
    val box = MapBox.of(rings)
}

/** A people of Genesis 10, and the son of Noah they descend from ("shem", "ham" or "japheth"). */
class AtlasPeople(val name: String, val branch: String, val x: Float, val y: Float)

class AtlasSpot(val place: AtlasPlace, val main: Boolean)

/** A place to be seen closer in, a mountain, water (a spring, well or pool) or something else. */
class AtlasLandmark(val place: AtlasPlace, val kind: Kind, val main: Boolean) {
    enum class Kind { MOUNTAIN, WATER, OTHER }
}

/**
 * A place: what it was then, and where it is today. [country] is an ISO code, or null if none is named.
 * [meaning] is what its name means, and [story] who named it and why, or what happened there, where there is something to tell.
 */
class AtlasPlace(
    val key: String, val name: String, val lat: Double, val lon: Double,
    val today: String, val country: String?, val note: String?, val refs: List<IntroRef>,
    val meaning: String? = null, val story: String? = null,
) {
    val x = lon.toFloat()
    val y = Mercator.y(lat)
}

/**
 * A journey: its way, about how long it is ([km], 0 if nobody knows), and what happened at its stops.
 * [about] tells how it is known and what is uncertain. A [hidden] one is drawn only once it is
 * chosen. [group] is what it is listed under where an era has many.
 */
class AtlasRoute(
    val key: String, val name: String, val tone: Int, val way: Way, val km: Int, val steps: List<AtlasStep>,
    val about: String? = null, val hidden: Boolean = false, val group: String? = null,
)

/**
 * A stop on a journey, [at] this distance along its way. [place] is null where only the journey
 * tells of it ("At sea"); [km] is about how far it is from the stop before, 0 if nobody knows.
 */
class AtlasStep(val name: String, val text: String, val place: AtlasPlace?, val at: Float, val km: Int, val refs: List<IntroRef>, val x: Float, val y: Float)

/** What stood or happened elsewhere in the world at the time. */
class AtlasEvent(val key: String, val name: String, val note: String, val x: Float, val y: Float)

/** Where a country of today has its name, and from which zoom it is shown ([rank], smaller is sooner). */
class Country(val code: String, val x: Float, val y: Float, val rank: Float)
