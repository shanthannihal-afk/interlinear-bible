package org.openinterlinear.bible.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * What God told Israel to do and not to do: the two greatest commandments, the Ten Commandments and
 * the other laws of Moses by topic, each with a short name and its verses. From assets/law (tools/law).
 */
class Laws(
    val intro: String,
    /** The two greatest commandments, and where Jesus named them. */
    val greatest: List<IntroRef>,
    /** The verse shown above the ten. */
    val tenRefs: List<IntroRef>,
    val ten: List<Commandment>,
    val topics: List<LawTopic>,
    val inEnglish: Boolean,
) {
    val all = topics.flatMap { it.laws }
    fun topic(key: String) = topics.firstOrNull { it.key == key }

    /** Where a verse stands here: among the ten, or in the topics whose laws come from it. */
    fun of(verseId: Int): List<Pair<String, String>> {
        fun List<IntroRef>.tell() = any { verseId in it.verseId..it.end }
        return ten.filter { (listOf(it.verses, it.again) + it.later).tell() }.map { "${it.number}" to it.title }
            .ifEmpty { topics.filter { t -> t.laws.any { it.refs.tell() } }.map { it.key to it.title } }
    }
}

/** One of the Ten Commandments. */
class Commandment(
    val number: Int,
    /** Something to do, or something not to do. */
    val isDo: Boolean,
    val title: String,
    /** Its verses in Exodus 20, and in Deuteronomy 5. */
    val verses: IntroRef,
    val again: IntroRef,
    /** Other verses on it, and those of the New Testament. */
    val refs: List<IntroRef>,
    val later: List<IntroRef>,
)

class LawTopic(val key: String, val title: String, val laws: List<Law>) {
    val dos = laws.count { it.isDo }
    val donts = laws.size - dos
}

class Law(val isDo: Boolean, val text: String, val refs: List<IntroRef>)

/** Puts the verses of [list] and the [words] of the reader's language together. */
internal fun readLaws(list: JSONObject, words: JSONObject, inEnglish: Boolean, labels: (JSONArray) -> List<IntroRef>): Laws {
    fun JSONArray.objects() = List(length()) { getJSONObject(it) }
    fun one(ref: String) = labels(JSONArray().put(ref)).first()
    fun JSONObject.isDo() = getString("kind") == "+"
    return Laws(
        words.getString("intro"), labels(list.getJSONArray("greatest")), labels(list.getJSONArray("tenRefs")),
        list.getJSONArray("ten").objects().mapIndexed { i, o ->
            Commandment(
                i + 1, o.isDo(), words.getJSONArray("commandments").getString(i), one(o.getString("text")), one(o.getString("again")),
                labels(o.getJSONArray("refs")), labels(o.getJSONArray("later")),
            )
        },
        list.getJSONArray("topics").objects().map { t ->
            val w = words.getJSONObject("topics").getJSONObject(t.getString("key"))
            LawTopic(t.getString("key"), w.getString("title"), t.getJSONArray("laws").objects().mapIndexed { i, o -> Law(o.isDo(), w.getJSONArray("laws").getString(i), labels(o.getJSONArray("refs"))) })
        },
        inEnglish,
    )
}
