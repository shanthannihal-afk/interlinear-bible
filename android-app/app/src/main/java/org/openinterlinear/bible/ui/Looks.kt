package org.openinterlinear.bible.ui

import android.icu.util.HebrewCalendar
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.ReadingPlan
import org.openinterlinear.bible.ui.theme.CardPair
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.Emblem
import org.openinterlinear.bible.ui.theme.Look
import org.openinterlinear.bible.ui.theme.Scene
import org.openinterlinear.bible.ui.theme.SceneCard
import org.openinterlinear.bible.ui.theme.onSceneQuiet
import org.openinterlinear.bible.ui.theme.widestWord

/** The background topics of the Today tab, each with its screen and the picture and colour it keeps everywhere. */
enum class Topic(val route: String, val scene: Scene, @StringRes val title: Int, @StringRes val note: Int) {
    LAW("law", Scene.LAW, R.string.law_title, R.string.law_short),
    TIMELINE("timeline", Scene.TIMELINE, R.string.timeline_title, R.string.timeline_short),
    CALENDAR("calendar", Scene.CALENDAR, R.string.calendar_title, R.string.calendar_short),
    LIFE("guide", Scene.LIFE, R.string.guide_title, R.string.guide_short),
    FAMILY("family", Scene.FAMILY, R.string.family_title, R.string.family_short),
    MAPS("maps", Scene.MAPS, R.string.atlas_title, R.string.atlas_short),
    OBJECTS("objects", Scene.OBJECTS, R.string.objects_title, R.string.objects_short),
    FINDS("finds", Scene.FINDS, R.string.finds_title, R.string.finds_short),
    EVIDENCE("evidence", Scene.EVIDENCE, R.string.evidence_title, R.string.evidence_short),
}

/** [topics] as picture cards, two side by side where their words have room; an odd last one is wide. */
@Composable
fun TopicCards(topics: List<Pair<Topic, () -> Unit>>, modifier: Modifier = Modifier) {
    val type = MaterialTheme.typography
    val width = max(
        widestWord(topics.map { stringResource(it.first.title) }, type.titleSmall),
        widestWord(topics.map { stringResource(it.first.note) }, type.bodySmall),
    ) + Codex.space.m * 2
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Codex.space.s)) {
        for (pair in topics.chunked(2)) {
            if (pair.size == 2) CardPair(width, { TopicCard(pair[0].first, it, onClick = pair[0].second) }, { TopicCard(pair[1].first, it, onClick = pair[1].second) })
            else TopicCard(pair[0].first, wide = true, onClick = pair[0].second)
        }
    }
}

@Composable
private fun TopicCard(topic: Topic, modifier: Modifier = Modifier, wide: Boolean = false, onClick: () -> Unit) {
    SceneCard(topic.scene, modifier, picture = if (wide) 128.dp else 100.dp, onClick = onClick) {
        Text(stringResource(topic.title), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(topic.note), Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodySmall, color = onSceneQuiet())
    }
}

// The colours of the tiles: inks of the same depth as the scenes, all dark enough for ivory.
private val Sea = Color(0xFF1F6A8C)
private val Night = Color(0xFF3B3F7A)
private val Ochre = Color(0xFF8F5410)
private val Clay = Color(0xFF7A3B1E)
private val Gold = Color(0xFF6E5200)
private val Rust = Color(0xFF8A3324)
private val Olive = Color(0xFF525E24)
private val Violet = Color(0xFF5A4A78)
private val Teal = Color(0xFF1E6A5F)
private val Slate = Color(0xFF4A5560)
private val Rubric = Color(0xFFA3301F)
private val Lapis = Color(0xFF2D4A8A)

/** How an era of Bible history looks, by its key in the database. */
fun eraLook(key: String): Look = when (key) {
    "beginnings" -> Look(Emblem.ARK, Sea)
    "patriarchs" -> Look(Emblem.TENT, Night)
    "egypt" -> Look(Emblem.PYRAMIDS, Ochre)
    "judges" -> Look(Emblem.HORN, Clay)
    "kingdom" -> Look(Emblem.CROWN, Gold)
    "divided" -> Look(Emblem.DIVIDED, Rust)
    "judah" -> Look(Emblem.CITY, Olive)
    "exile" -> Look(Emblem.ZIGGURAT, Violet)
    "persia" -> Look(Emblem.TEMPLE, Teal)
    "between" -> Look(Emblem.LAMPSTAND, Slate)
    "jesus" -> Look(Emblem.CROSS, Rubric)
    "church" -> Look(Emblem.SHIP, Lapis)
    else -> Look(Emblem.SCROLL, Slate)
}

/** How an article looks: "Life in Bible times" by its key, the family articles with "family-" before it. */
fun articleLook(key: String): Look = when (key) {
    "home" -> Look(Emblem.HOUSE, Clay)
    "marriage" -> Look(Emblem.PEOPLE, Rust)
    "food" -> Look(Emblem.MEAL, Ochre)
    "clothing" -> Look(Emblem.TUNIC, Violet)
    "farming" -> Look(Emblem.BARLEY, Gold)
    "figs" -> Look(Emblem.FIG, Violet)
    "fruit" -> Look(Emblem.GRAPES, Olive)
    "shepherds" -> Look(Emblem.SHEEP, Olive)
    "work" -> Look(Emblem.TOOLS, Slate)
    "measures" -> Look(Emblem.SCALES, Teal)
    "time" -> Look(Emblem.SUN, Ochre)
    "travel" -> Look(Emblem.SANDALS, Clay)
    "towns" -> Look(Emblem.GATE, Olive)
    "honour" -> Look(Emblem.JAR, Sea)
    "worship" -> Look(Emblem.ALTAR, Rubric)
    "purity" -> Look(Emblem.WATER, Lapis)
    "synagogue" -> Look(Emblem.SCROLL, Night)
    "rome" -> Look(Emblem.COLUMN, Rust)
    "death" -> Look(Emblem.TOMB, Slate)
    "writing" -> Look(Emblem.PEN, Teal)
    "sign-robe" -> Look(Emblem.TORN, Violet)
    "sign-corban" -> Look(Emblem.TABLETS, Slate)
    "sign-wedding" -> Look(Emblem.LAMP, Rust)
    "sign-birth" -> Look(Emblem.SWADDLED, Sea)
    "sign-covenant" -> Look(Emblem.STONE, Olive)
    "sign-welcome" -> Look(Emblem.SANDALS, Clay)
    "sign-hands" -> Look(Emblem.HAND, Gold)
    "sign-grief" -> Look(Emblem.WATER, Night)
    "sign-vows" -> Look(Emblem.SCALES, Teal)
    "sign-words" -> Look(Emblem.TASSEL, Lapis)
    "sign-day" -> Look(Emblem.SUN, Ochre)
    "sign-prophets" -> Look(Emblem.JAR, Rubric)
    "sign-jesus" -> Look(Emblem.CROSS, Rubric)
    "sign-apostles" -> Look(Emblem.SHIP, Lapis)
    "family-about" -> Look(Emblem.FAMILY, Olive)
    "family-ages" -> Look(Emblem.TREE, Teal)
    "family-nations" -> Look(Emblem.NATIONS, Sea)
    "family-kings" -> Look(Emblem.CROWN, Gold)
    "family-found" -> Look(Emblem.STONE, Slate)
    "family-growth" -> Look(Emblem.PEOPLE, Clay)
    else -> Look(Emblem.SCROLL, Slate)
}

/** How a family line looks, in the colour it has on the tree where it has one. */
fun lineLook(key: String): Look = when (key) {
    "adam-noah" -> Look(Emblem.ARK, Slate)
    "noah-abraham" -> Look(Emblem.TENT, Sea)
    "patriarchs" -> Look(Emblem.STARS, Night)
    "tribes" -> Look(Emblem.TRIBES, Ochre)
    "judah-david" -> Look(Emblem.LYRE, Rust)
    "matthew" -> Look(Emblem.STAR, Rubric)
    "luke" -> Look(Emblem.LAMP, Gold)
    "priests" -> Look(Emblem.ALTAR, Teal)
    "kings-united" -> Look(Emblem.CROWN, Gold)
    "kings-judah" -> Look(Emblem.CITY, Rubric)
    "kings-israel" -> Look(Emblem.DIVIDED, Violet)
    "herods" -> Look(Emblem.COLUMN, Slate)
    else -> Look(Emblem.FAMILY, Olive)
}

/** How a feast looks, by [org.openinterlinear.bible.calendar.Feast.id]. */
fun feastLook(id: String): Look = when (id) {
    "sabbath" -> Look(Emblem.SUNSET, Lapis)
    "passover" -> Look(Emblem.SHEEP, Rubric)
    "unleavened" -> Look(Emblem.FLATBREAD, Ochre)
    "firstfruits" -> Look(Emblem.BARLEY, Gold)
    "weeks" -> Look(Emblem.LOAVES, Clay)
    "trumpets" -> Look(Emblem.HORN, Rust)
    "atonement" -> Look(Emblem.INCENSE, Slate)
    "tabernacles" -> Look(Emblem.BOOTH, Olive)
    "eighth" -> Look(Emblem.JAR, Sea)
    "purim" -> Look(Emblem.CROWN, Violet)
    "dedication" -> Look(Emblem.LAMPSTAND, Teal)
    "newmoon" -> Look(Emblem.NEW_MOON, Night)
    else -> Look(Emblem.SCROLL, Slate)
}

fun planLook(plan: ReadingPlan): Look = when (plan.id) {
    "gospels30" -> Look(Emblem.CROSS, Rubric)
    "nt90" -> Look(Emblem.SHIP, Lapis)
    "wisdom60" -> Look(Emblem.LYRE, Violet)
    "bible365" -> Look(Emblem.SCROLL, Olive)
    else -> Look(Emblem.SCROLL, Slate)
}

/** What the land looks like in a month of the Hebrew year ([HebrewCalendar] month numbers). */
fun seasonScene(month: Int): Scene = when (month) {
    HebrewCalendar.ADAR_1, HebrewCalendar.ADAR, HebrewCalendar.NISAN, HebrewCalendar.IYAR -> Scene.SPRING
    HebrewCalendar.SIVAN, HebrewCalendar.TAMUZ, HebrewCalendar.AV, HebrewCalendar.ELUL -> Scene.SUMMER
    HebrewCalendar.TISHRI, HebrewCalendar.HESHVAN -> Scene.AUTUMN
    else -> Scene.WINTER
}
