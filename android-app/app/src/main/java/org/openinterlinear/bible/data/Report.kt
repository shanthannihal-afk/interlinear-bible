package org.openinterlinear.bible.data

import java.net.URLEncoder

/** A reader's report of a problem, as text. The app itself sends nothing: the reader sends it, and sees all of it before. */
object Report {
    /** Where reports are sent to. */
    const val EMAIL = "shanthannihal@gmail.com"
    private const val ISSUES = "https://github.com/shanthannihal-afk/interlinear-bible/issues/new"
    /** GitHub refuses longer addresses. */
    private const val LONGEST = 7000
    private const val TITLE = 70

    /** The first line of [words], for the subject. */
    fun title(words: String): String {
        val line = words.trim().lineSequence().first().trim()
        return if (line.length <= TITLE) line else line.take(TITLE).substringBeforeLast(' ').trimEnd() + "…"
    }

    fun body(words: String, details: String): String = "${words.trim()}\n\n---\n$details"

    /**
     * GitHub's page for a new issue with the report filled in. Of one that is too long the end of [details] is left
     * out, which is the least useful part of the record of a crash, and then the end of the words.
     */
    fun issueUrl(words: String, details: String): String {
        fun url(w: String, d: String) = "$ISSUES?title=${encode(title(w))}&body=${encode(body(w, d))}"
        val lines = details.lines()
        for (n in lines.size downTo 1) url(words, lines.take(n).joinToString("\n")).let { if (it.length <= LONGEST) return it }
        var short = words.trim()
        while (url("$short…", lines.first()).length > LONGEST) short = short.dropLast(short.length / 10 + 1)
        return url("$short…", lines.first())
    }

    fun mailUrl(words: String, details: String, app: String): String =
        "mailto:$EMAIL?subject=${encode("$app: ${title(words)}")}&body=${encode(body(words, details))}"

    private fun encode(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
}
