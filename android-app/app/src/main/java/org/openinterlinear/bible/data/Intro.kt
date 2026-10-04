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
    /** True when the text is shown in English because the reader's language has no translation yet. */
    val inEnglish: Boolean,
    /** "machine" or "reviewed" for a translation; null for the English original. */
    val translation: String?,
)

/** Land, lakes and rivers: [points] are longitude, latitude pairs. */
class MapShape(val kind: String, val points: FloatArray)
