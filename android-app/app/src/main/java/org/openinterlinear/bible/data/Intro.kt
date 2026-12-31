package org.openinterlinear.bible.data

/** A place on the book maps. */
data class IntroPlace(val key: String, val name: String, val lat: Double, val lon: Double)

enum class PlaceRole { WRITTEN, SETTING, FIND }

/** A map marker: a place and why it is on this book's map (written, setting, find site). */
data class MapMarker(val place: IntroPlace, val roles: Set<PlaceRole>)

/** A manuscript or archaeological find related to a book. */
data class IntroFind(val key: String, val name: String, val date: String, val kept: String, val note: String, val site: IntroPlace)

/** "12:1-3" in a book, and the verse it opens. */
data class IntroVerse(val label: String, val verseId: Int)

data class BookIntro(
    val bookId: Int,
    /** The book's name in Hebrew or Greek, its transliteration and meaning. */
    val original: String,
    val translit: String,
    val meaning: String,
    val genre: String,
    val author: String,
    val date: String,
    val written: String,
    val audience: String,
    val summary: String,
    val purpose: String,
    val history: String,
    val themes: List<String>,
    val verses: List<IntroVerse>,
    val markers: List<MapMarker>,
    val finds: List<IntroFind>,
    /** "The world at the time": rulers, empires and the religious situation. */
    val world: String,
    /** Daily-life customs that help to understand the book. */
    val life: List<LifeTopic>,
    /** Where the book fits in Bible history; null if the data has no timeline. */
    val timeline: BookTimeline?,
    /** True when the text is shown in English because the reader's language has no translation yet. */
    val inEnglish: Boolean,
    /** "machine" or "reviewed" for a translation; null for the English original. */
    val translation: String?,
)

/** Land, lakes and rivers: [points] are longitude, latitude pairs. */
class MapShape(val kind: String, val points: FloatArray)

/** A Bible reference from the content, e.g. "Leviticus 19:9–10", and the verse it opens. */
data class IntroRef(val label: String, val verseId: Int, val end: Int = verseId)

/** A custom of daily life, with the verses it explains and the guide article that says more. */
data class LifeTopic(val title: String, val text: String, val refs: List<IntroRef>, val guide: String?)

/** A period of Bible history, e.g. "Exile in Babylon", 586–539 BC. */
data class Era(val key: String, val name: String, val dates: String, val summary: String, val powers: String)

/**
 * A book on the timeline of [eras]: when its events happen ([events], null for books such as Psalms
 * that tell no story), when it was written, and where scholars disagree, a second view ([alt]).
 * Ranges are indices into [eras].
 */
data class BookTimeline(
    val eras: List<Era>,
    val events: IntRange,
    val note: String,
)

/** One era of the whole-Bible timeline, with the books whose story (or writing) falls in it. */
data class TimelineEra(val era: Era, val books: List<Book>)

/** A "Life in Bible times" article. */
data class GuideArticle(
    val key: String,
    val title: String,
    val summary: String,
    val sections: List<GuideSection>,
    /** True when shown in English because the reader's language has no translation yet. */
    val inEnglish: Boolean,
    val translation: String?,
) {
    /** Whether it tells what people's acts meant, rather than how they lived. */
    val isSign get() = key.startsWith("sign-")
}

data class GuideSection(val title: String, val text: String, val refs: List<IntroRef>)
