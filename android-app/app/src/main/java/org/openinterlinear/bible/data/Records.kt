package org.openinterlinear.bible.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * What the Bible records of places: land that was bought and wells, the miracles of Jesus and the
 * houses he was in. From assets/records/records.json and records-en.json … (tools/records).
 */
class Records(val topics: List<RecordTopic>, val inEnglish: Boolean) {
    val all = topics.flatMap { it.records }
    fun of(key: String) = all.firstOrNull { it.key == key }
    fun topic(key: String) = topics.firstOrNull { it.key == key }
    /** What is recorded of a place, by its key on the maps. */
    fun at(place: String) = all.filter { it.place?.key == place }
}

/** "land", "miracles" or "houses", with the parts of its list. */
class RecordTopic(val key: String, val groups: List<String>, val records: List<Record>) {
    /** Where its records are on the map: those of one spot together. */
    val pins = records.filter { it.spot != null }.groupBy { it.spot }.map { (spot, here) -> RecordPin(here.first().key, here.first().where, spot!!.first, spot.second, here) }
    val box = around(pins)

    companion object {
        /** The part of the map with all [pins] in it, and a little around them for their names. */
        fun around(pins: List<RecordPin>): MapBox {
            val box = MapBox(pins.minOf { it.x }, pins.minOf { it.y }, pins.maxOf { it.x }, pins.maxOf { it.y })
            val room = maxOf(box.width, box.height) * 0.08f + 0.001f
            return MapBox(box.left - room, box.top - room, box.right + room, box.bottom + room)
        }
    }
}

/** One spot on the map with all that is recorded of it; [key] is that of its first record. */
class RecordPin(val key: String, val name: String, val x: Float, val y: Float, val records: List<Record>) {
    val count = records.sumOf { it.items.size.coerceAtLeast(1) }
}

class Record(
    val key: String,
    val topic: String,
    /** The part of the list it belongs to. */
    val group: String,
    val era: String,
    /** What happened, or for the miracles where. */
    val name: String,
    /** The place on the maps, if they have it. */
    val place: AtlasPlace?,
    /** The name of the place. */
    val where: String,
    /** Where it is today, where [place] does not tell. */
    val today: String?,
    /** The point on the map, or null if nobody knows where it was. */
    val spot: Pair<Float, Float>?,
    val sure: Sure,
    /** Who bought it, from whom, for how much: the kind of fact ("buyer") and what is known. */
    val facts: List<Pair<String, String>>,
    val text: String,
    val refs: List<IntroRef>,
    /** What was measured, in metres, and what it is: length and width of something on the ground, or the [depth] of a well. */
    val drawn: String,
    val plan: Pair<Float, Float>?,
    val depth: Float?,
    val sources: List<String>,
    /** The miracles of a place. */
    val items: List<RecordItem>,
) {
    /** How well the place is known. */
    enum class Sure { KNOWN, TRADITION, ABOUT }

    val allRefs get() = refs + items.flatMap { it.refs }
}

class RecordItem(val name: String, val text: String, val refs: List<IntroRef>)

/** Puts the facts of [list] and the words of the reader's language together. */
internal fun readRecords(list: JSONObject, own: JSONObject?, english: JSONObject, atlas: Atlas, labels: (JSONArray) -> List<IntroRef>): Records {
    fun JSONArray.objects() = List(length()) { getJSONObject(it) }
    val records = list.getJSONArray("records").objects().map { o ->
        val key = o.getString("key")
        val words = own?.optJSONObject(key) ?: english.getJSONObject(key)
        val place = atlas.places[o.optString("place")]
        val at = o.optJSONArray("at")
        val where = words.optString("place").ifEmpty { place?.name.orEmpty() }
        val facts = words.optJSONObject("facts")
        Record(
            key, o.getString("topic"), o.getString("group"), o.getString("era"), words.optString("name").ifEmpty { where },
            place, where, words.optString("today").ifEmpty { null },
            at?.let { it.getDouble(1).toFloat() to Mercator.y(it.getDouble(0)) } ?: place?.let { it.x to it.y },
            when (o.getString("sure")) { "known" -> Record.Sure.KNOWN; "tradition" -> Record.Sure.TRADITION; else -> Record.Sure.ABOUT },
            facts?.let { f -> f.keys().asSequence().map { it to f.getString(it) }.toList() }.orEmpty(),
            words.optString("text"), o.optJSONArray("refs")?.let(labels).orEmpty(), words.optString("drawn"),
            o.optJSONArray("plan")?.let { it.getDouble(0).toFloat() to it.getDouble(1).toFloat() }, o.optDouble("depth").takeIf { !it.isNaN() }?.toFloat(),
            o.optJSONArray("sources")?.let { s -> List(s.length()) { s.getString(it) } }.orEmpty(),
            o.optJSONArray("items")?.objects().orEmpty().map { i ->
                val w = words.getJSONObject("items").getJSONArray(i.getString("key"))
                RecordItem(w.getString(0), w.getString(1), labels(i.getJSONArray("refs")))
            },
        )
    }
    return Records(
        list.getJSONArray("topics").objects().map { t ->
            RecordTopic(t.getString("key"), t.getJSONArray("groups").let { g -> List(g.length()) { g.getString(it) } }, records.filter { it.topic == t.getString("key") })
        },
        own == null,
    )
}
