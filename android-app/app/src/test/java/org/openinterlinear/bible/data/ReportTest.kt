package org.openinterlinear.bible.data

import java.net.URLDecoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportTest {
    private val details = "App: 1.10.0 (33)\nAndroid: 13 (API 33)"

    private fun body(url: String) = URLDecoder.decode(url.substringAfter("body="), "UTF-8")

    @Test
    fun theSubjectIsTheFirstLine() {
        assertEquals("The map is empty", Report.title("  The map is empty\nI opened Paul's journeys."))
        val long = Report.title("word ".repeat(40))
        assertTrue(long, long.length <= 71 && long.endsWith("word…"))
    }

    @Test
    fun allOfAReportIsInTheLinks() {
        val words = "యాప్ ఆగిపోయింది & more + 100 %"
        for (url in listOf(Report.issueUrl(words, details), Report.mailUrl(words, details, "Hebrew Greek Bible"))) {
            assertEquals(Report.body(words, details), body(url))
            assertTrue(url, ' ' !in url && '+' !in url)
        }
    }

    @Test
    fun aLongReportStillOpensGitHub() {
        val crash = (1..400).joinToString("\n") { "    at org.example.Something.line$it(Something.kt)" }
        val url = Report.issueUrl("It stopped", "$details\n\nLast crash: 2027-01-01T10:00\n$crash")
        assertTrue(url.length <= 7000)
        // The start of the record, which says what went wrong, is kept.
        assertTrue(body(url).contains("line1("))

        val words = Report.issueUrl("సమస్య ".repeat(900), details)
        assertTrue(words.length <= 7000)
        assertTrue(body(words).contains("App: 1.10.0") && body(words).contains("…"))
    }
}
