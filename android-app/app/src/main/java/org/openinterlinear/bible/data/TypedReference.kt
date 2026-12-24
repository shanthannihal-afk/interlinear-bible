package org.openinterlinear.bible.data

import java.text.Normalizer

/**
 * A place in the Bible as someone types it: "John 3:16", "1 cor 13", "యోహాను 3:16".
 * [verse] is 0 for a whole chapter; [exact] is false when only a book's name was typed.
 */
data class TypedReference(val book: Int, val chapter: Int, val verse: Int, val exact: Boolean = true) {
    companion object {
        // A book (with its number, "1 John"), then a chapter, a verse and the end of a range, each optional.
        private val PATTERN = Regex(
            """^((?:[1-3]\s*)?\p{L}[\p{L}\p{M}\s.'’-]*?)\s*(?:(\d{1,3})(?:\s*[:.,]\s*(\d{1,3})|\s+(\d{1,3}))?\s*(?:[-–—][\d\s:.,]*)?)?$""",
        )

        /** Short forms that are not simply the start of the English name. */
        private val SHORT = mapOf(
            "gn" to 1, "dt" to 5, "jdg" to 7, "1kgs" to 11, "2kgs" to 12, "jb" to 18, "pss" to 19, "prv" to 20,
            "songofsolomon" to 22, "sos" to 22, "canticles" to 22, "ezk" to 26, "dn" to 27, "jl" to 29, "zph" to 36,
            "hg" to 37, "zch" to 38, "mt" to 40, "mk" to 41, "mrk" to 41, "lk" to 42, "jn" to 43, "jhn" to 43, "rm" to 45,
            "php" to 50, "phm" to 57, "phlm" to 57, "jas" to 59, "jms" to 59, "1pt" to 60, "2pt" to 61,
            "1jn" to 62, "2jn" to 63, "3jn" to 64, "rv" to 66,
        )

        /**
         * The place [text] names, or null if it is not a reference. [names] are lists of the 66
         * books' names, the reader's language first; [chapters] is how many each book has.
         */
        fun parse(text: String, names: List<List<String>>, chapters: List<Int>): TypedReference? {
            val typed = buildString { for (c in text.trim()) append(if (c.isDigit()) c.digitToInt().toString() else c) }
                .filterNot { it == '\u200C' || it == '\u200D' }
            val match = PATTERN.matchEntire(typed) ?: return null
            val chapter = match.groupValues[2].toIntOrNull()
            val verse = (match.groupValues[3].ifEmpty { match.groupValues[4] }).toIntOrNull() ?: 0
            val book = book(key(match.groupValues[1]), names, whole = chapter == null) ?: return null
            val count = chapters.getOrNull(book - 1) ?: return null
            return when {
                chapter == null -> TypedReference(book, 1, 0, exact = false)
                // "Jude 5" means the fifth verse: the book has only one chapter.
                count == 1 && verse == 0 && chapter > 1 -> TypedReference(book, 1, chapter)
                chapter in 1..count -> TypedReference(book, chapter, verse)
                else -> null
            }
        }

        private fun book(typed: String, names: List<List<String>>, whole: Boolean): Int? {
            val keys = names.map { list -> list.map(::key) }
            for (list in keys) list.indexOf(typed).let { if (it >= 0) return it + 1 }
            if (whole) return null // "love" or "mar" alone is a word to search for, not a book
            SHORT[typed]?.let { return it }
            if (typed.count { it.isLetter() } < 2) return null
            for (list in keys) list.indexOfFirst { it.startsWith(typed) }.let { if (it >= 0) return it + 1 }
            // Close spellings: "Revelations", "ఆదికాండము" for "ఆదికాండం".
            val need = maxOf(4, (typed.length * 3 + 4) / 5)
            for (list in keys) {
                val best = list.indices.maxByOrNull { list[it].commonPrefixWith(typed).length } ?: continue
                if (list[best].commonPrefixWith(typed).length >= need) return best + 1
            }
            return null
        }

        /** Lower case, without spaces, dots or Latin accents, so "1 Cor." and "génesis" match. */
        private fun key(name: String) = Normalizer.normalize(name.lowercase(), Normalizer.Form.NFD)
            .filter { it !in '\u0300'..'\u036F' && (it.isLetterOrDigit() || it.category in MARKS) }

        private val MARKS = setOf(CharCategory.NON_SPACING_MARK, CharCategory.COMBINING_SPACING_MARK)
    }
}
