package org.openinterlinear.bible.ui.map

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.OwnTexts
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Record
import org.openinterlinear.bible.data.Records
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.Topic
import org.openinterlinear.bible.ui.guide.BANNER
import org.openinterlinear.bible.ui.guide.RefChips
import org.openinterlinear.bible.ui.objects.AssetPicture
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.CodexPageTopBar
import org.openinterlinear.bible.ui.theme.Emblem
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.InkCard
import org.openinterlinear.bible.ui.theme.LinkText
import org.openinterlinear.bible.ui.theme.Look
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.PageTitle
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.SceneCard
import org.openinterlinear.bible.ui.theme.SectionTitle
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.page
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.uiLanguage

/** What is recorded of places, as cards of the maps page and pins on the map: by its key in the assets. */
enum class RecordKind(val key: String, @StringRes val title: Int, @StringRes val short: Int, @StringRes val intro: Int, val look: Look) {
    LAND("land", R.string.records_land_title, R.string.records_land_short, R.string.records_land_intro, Look(Emblem.SCALES, Color(0xFF525E24))),
    MIRACLES("miracles", R.string.records_miracles_title, R.string.records_miracles_short, R.string.records_miracles_intro, Look(Emblem.HAND, Color(0xFF6E5200))),
    HOUSES("houses", R.string.records_houses_title, R.string.records_houses_short, R.string.records_houses_intro, Look(Emblem.HOUSE, Color(0xFF7A3B1E)));

    companion object {
        fun of(key: String?) = entries.firstOrNull { it.key == key }
    }
}

private val WELL_LOOK = Look(Emblem.WATER, Color(0xFF2D4A8A))
private val Record.look get() = if (group == "wells") WELL_LOOK else RecordKind.of(topic)!!.look

private fun groupTitle(topic: String, group: String) = when ("$topic-$group") {
    "land-land" -> R.string.records_land
    "land-wells" -> R.string.records_wells
    "miracles-galilee" -> R.string.records_galilee
    "miracles-beyond" -> R.string.records_beyond
    "miracles-judea" -> R.string.records_judea
    "houses-child" -> R.string.records_child
    "houses-galilee" -> R.string.records_galilee_tyre
    "houses-judea" -> R.string.records_bethany_jericho
    else -> R.string.records_jerusalem
}

private fun factTitle(fact: String) = when (fact) {
    "buyer" -> R.string.record_buyer
    "seller" -> R.string.record_seller
    "price" -> R.string.record_price
    "size" -> R.string.record_size
    "digger" -> R.string.record_digger
    else -> R.string.record_depth
}

/** What the place is known by, or null where it is known well. */
internal fun sureNote(sure: Record.Sure) = when (sure) {
    Record.Sure.KNOWN -> null
    Record.Sure.TRADITION -> R.string.record_tradition
    Record.Sure.ABOUT -> R.string.record_about
}

/** One topic, part by part: every purchase and well, every place with its miracles, or every house. */
@Composable
fun RecordsScreen(container: AppContainer, topic: String, onBack: () -> Unit, onRecord: (String) -> Unit, onMap: () -> Unit) {
    val lang = uiLanguage()
    val kind = RecordKind.of(topic) ?: RecordKind.LAND
    val records by produceState<Records?>(null, lang) { value = container.objects.records(lang) }
    val bar = rememberBarScroll()
    PageScaffold(Modifier.barScroll(bar), topBar = { BackTopBar(stringResource(kind.title), onBack, bar) }) { padding ->
        val all = records ?: return@PageScaffold Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        val t = all.topic(kind.key) ?: return@PageScaffold
        LazyColumn(
            contentPadding = padding.page(),
            verticalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            item {
                SceneCard(Topic.MAPS.scene, picture = BANNER) {
                    Text(stringResource(kind.intro), style = MaterialTheme.typography.bodyMedium)
                }
            }
            item { Pill(stringResource(R.string.records_map), onMap, icon = painterResource(R.drawable.ic_globe), emphasized = true) }
            for (g in t.groups) {
                item(key = "group-$g") { SectionTitle(stringResource(groupTitle(t.key, g)), Modifier.padding(top = Codex.space.m)) }
                items(t.records.filter { it.group == g }, key = { it.key }) { r ->
                    InkCard(onClick = { onRecord(r.key) }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Codex.space.m)) {
                            AssetPicture("places/${r.place?.key}.webp", r.look, 84.dp)
                            Column(Modifier.weight(1f)) {
                                if (r.where.isNotEmpty() && r.where != r.name) Text(r.where, style = MaterialTheme.typography.labelMedium, color = Codex.colors.rubric)
                                Text(r.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                                if (r.items.isEmpty()) Text(
                                    r.text, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis,
                                )
                                for (i in r.items) Text(i.name, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            if (all.inEnglish || lang != "en") item {
                Text(
                    stringResource(if (all.inEnglish) R.string.atlas_in_english else R.string.machine_translated), Modifier.padding(top = Codex.space.s),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

/** One purchase, well or house, or all the miracles of one place: what the Bible says, how large it was, and where it is. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordScreen(container: AppContainer, key: String, onBack: () -> Unit, onOpenVerse: (Int) -> Unit, onPlace: (String) -> Unit, onMap: (topic: String, record: String) -> Unit) {
    val lang = uiLanguage()
    val records by produceState<Records?>(null, lang) { value = container.objects.records(lang) }
    val bar = rememberBarScroll()
    val scroll = rememberScrollState()
    val record = records?.of(key)
    PageScaffold(
        Modifier.barScroll(bar),
        topBar = { CodexPageTopBar(stringResource(RecordKind.of(key.substringBefore('-'))?.title ?: R.string.atlas_title), record?.name.orEmpty(), titleShown = scroll.value > 520, onBack = onBack, scroll = bar) },
    ) { padding ->
        val r = record ?: return@PageScaffold Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        val type = MaterialTheme.typography
        val quiet = MaterialTheme.colorScheme.onSurfaceVariant
        val uri = LocalUriHandler.current
        Column(Modifier.verticalScroll(scroll).padding(padding).padding(horizontal = Codex.space.l).padding(bottom = Codex.space.xl)) {
            val place = r.place
            if (place == null) AssetPicture("places/none.webp", r.look, 160.dp, Modifier.align(Alignment.CenterHorizontally))
            else PlaceView(container.objects, place.key, place.name, Modifier.align(Alignment.CenterHorizontally))
            if (r.where.isNotEmpty() && r.where != r.name) Eyebrow(r.where, Modifier.padding(top = Codex.space.l))
            PageTitle(r.name, Modifier.padding(top = if (r.where.isNotEmpty() && r.where != r.name) 0.dp else Codex.space.l))
            if (r.facts.isNotEmpty()) InkCard(Modifier.padding(top = Codex.space.m)) {
                Column(verticalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                    for ((fact, value) in r.facts) Column(Modifier.fillMaxWidth()) {
                        Text(stringResource(factTitle(fact)), style = type.labelMedium, color = Codex.colors.rubric)
                        Text(value, style = type.bodyLarge)
                    }
                }
            }
            if (r.text.isNotEmpty()) Text(r.text, Modifier.padding(top = Codex.space.m), style = type.bodyLarge)
            RefChips(r.refs, onOpenVerse)
            for (i in r.items) {
                SectionTitle(i.name, Modifier.padding(top = Codex.space.l))
                Text(i.text, Modifier.padding(top = Codex.space.xs), style = type.bodyLarge)
                RefChips(i.refs, onOpenVerse)
            }
            if (r.plan != null) GroundPlan(r.drawn, r.plan, lang, Modifier.padding(top = Codex.space.l))
            if (r.depth != null) WellShaft(r.drawn, r.depth, lang, Modifier.padding(top = Codex.space.l))
            Eyebrow(stringResource(R.string.place_today), Modifier.padding(top = Codex.space.l))
            Text(r.today ?: r.place?.todayIn(lang).orEmpty(), style = type.bodyMedium)
            sureNote(r.sure)?.let { Text(stringResource(it), style = type.bodyMedium, color = quiet) }
            FlowRow(Modifier.padding(top = Codex.space.l), horizontalArrangement = Arrangement.spacedBy(Codex.space.s), verticalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                if (r.spot != null) Pill(stringResource(R.string.place_on_map), { onMap(r.topic, r.key) }, icon = painterResource(R.drawable.ic_globe), emphasized = true)
                r.place?.let { p -> Pill(stringResource(R.string.place_photo), { onPlace(p.key) }, icon = painterResource(R.drawable.ic_picture)) }
            }
            if (r.sources.isNotEmpty()) {
                Eyebrow(stringResource(R.string.objects_sources), Modifier.padding(top = Codex.space.l))
                for (s in r.sources) LinkText(siteOf(s), { runCatching { uri.openUri(s) } })
            }
        }
    }
}

/** The name of the website that a source is on. */
private fun siteOf(url: String) = url.substringAfter("://").substringBefore('/').removePrefix("www.").removePrefix("classic.")

private const val PERSON_M = 1.7f

/** How far a step back on the ground goes across and up in the drawing. */
private const val BACK_X = 0.42f
private const val BACK_Y = 0.55f

/** Something on the ground, [plan] metres long and wide, drawn to scale with a person beside it. */
@Composable
private fun GroundPlan(name: String, plan: Pair<Float, Float>, lang: String, modifier: Modifier) {
    val (long, wide) = plan
    val metres = stringResource(R.string.atlas_metres)
    val number = remember(lang) { NumberFormat.getInstance(OwnTexts.numbers(lang)) }
    val size = metres.format(number.format(long) + " × " + number.format(wide))
    val scheme = MaterialTheme.colorScheme
    val ground = Codex.colors.rubric
    val measurer = rememberTextMeasurer()
    val label = MaterialTheme.typography.labelMedium.copy(color = scheme.onSurface)
    InkCard(modifier) {
        Eyebrow(name)
        Text(size, style = MaterialTheme.typography.titleMedium)
        // As wide as the card, and as high as that makes it.
        val across = long + wide * BACK_X + PERSON_M * 1.4f
        val up = max(wide * BACK_Y, PERSON_M) + PERSON_M * 0.1f
        Canvas(Modifier.padding(vertical = Codex.space.m).widthIn(max = 420.dp).fillMaxWidth().aspectRatio(across / (up + across * 0.08f)).semantics { contentDescription = "$name, $size" }) {
            val under = 20.dp.toPx()
            val beside = 34.dp.toPx()
            val scale = min((this.size.width - beside) / across, (this.size.height - under) / up)
            val left = PERSON_M * 1.4f * scale
            val foot = this.size.height - under
            fun at(x: Float, back: Float) = Offset(left + (x + back * BACK_X) * scale, foot - back * BACK_Y * scale)
            val field = Path().apply { at(0f, 0f).let { moveTo(it.x, it.y) }; for ((x, b) in listOf(long to 0f, long to wide, 0f to wide)) at(x, b).let { lineTo(it.x, it.y) }; close() }
            drawPath(field, ground, 0.14f)
            // A line every ten metres, or for something small every metre.
            val step = if (long > 12f) 10f else 1f
            var x = step
            while (x < long - 0.01f) { drawLine(ground, at(x, 0f), at(x, wide), 1.dp.toPx(), alpha = 0.35f); x += step }
            var b = step
            while (b < wide - 0.01f) { drawLine(ground, at(0f, b), at(long, b), 1.dp.toPx(), alpha = 0.35f); b += step }
            drawPath(field, ground, style = Stroke(2.4.dp.toPx(), join = StrokeJoin.Round))
            person(at(0f, 0f) - Offset(PERSON_M * 0.7f * scale, 0f), PERSON_M * scale, scheme.onSurface)
            val t = measurer.measure(metres.format(number.format(long)), label)
            drawText(t, topLeft = Offset(at(long / 2, 0f).x - t.size.width / 2, foot + 3.dp.toPx()))
            val side = measurer.measure(metres.format(number.format(wide)), label)
            at(long, wide / 2).let { drawText(side, topLeft = Offset(it.x + 6.dp.toPx(), it.y)) }
        }
        Text(stringResource(R.string.records_scale), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
    }
}

/** A well cut open, [depth] metres deep, to scale with a person beside its mouth. */
@Composable
private fun WellShaft(name: String, depth: Float, lang: String, modifier: Modifier) {
    val metres = stringResource(R.string.atlas_metres)
    val number = remember(lang) { NumberFormat.getIntegerInstance(OwnTexts.numbers(lang)) }
    val deep = metres.format(number.format(depth.roundToInt()))
    val scheme = MaterialTheme.colorScheme
    val earth = Codex.colors.rubric
    val water = WELL_LOOK.color
    val measurer = rememberTextMeasurer()
    val label = MaterialTheme.typography.labelMedium.copy(color = scheme.onSurface)
    val floors = stringResource(R.string.records_floors, number.format((depth / FLOOR_M).roundToInt()))
    InkCard(modifier) {
        Eyebrow(name)
        Text(deep, style = MaterialTheme.typography.titleMedium)
        Text(floors, style = MaterialTheme.typography.bodyMedium)
        Canvas(Modifier.fillMaxWidth().padding(vertical = Codex.space.m).height(300.dp).semantics { contentDescription = "$name, $deep. $floors" }) {
            val scale = size.height / (depth * 1.06f + PERSON_M * 1.3f)
            val top = PERSON_M * 1.3f * scale
            val middle = size.width * 0.42f
            val half = (WELL_WIDE_M / 2 * scale).coerceAtLeast(5.dp.toPx())
            val foot = top + depth * scale
            drawRect(earth, Offset(0f, top), Size(size.width, size.height - top), 0.13f)
            drawRect(scheme.surfaceContainerLow, Offset(middle - half, top), Size(half * 2, foot - top))
            drawRect(water, Offset(middle - half, foot - WATER_M * scale), Size(half * 2, WATER_M * scale), 0.8f)
            val wall = 1.6.dp.toPx()
            drawLine(earth, Offset(0f, top), Offset(middle - half, top), wall)
            drawLine(earth, Offset(middle + half, top), Offset(size.width, top), wall)
            drawPath(Path().apply { moveTo(middle - half, top); lineTo(middle - half, foot); lineTo(middle + half, foot); lineTo(middle + half, top) }, earth, style = Stroke(wall, join = StrokeJoin.Round))
            person(Offset(middle - half - PERSON_M * scale, top), PERSON_M * scale, scheme.onSurface)
            var m = 10
            while (m <= depth) {
                val y = top + m * scale
                drawLine(scheme.onSurface, Offset(middle + half + 5.dp.toPx(), y), Offset(middle + half + 14.dp.toPx(), y), 1.dp.toPx())
                val t = measurer.measure(metres.format(number.format(m)), label)
                drawText(t, topLeft = Offset(middle + half + 18.dp.toPx(), y - t.size.height / 2))
                m += 10
            }
        }
        Text(stringResource(R.string.records_scale_depth), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
    }
}

/** A floor of a building of today; the width of a well, and the water in it as it is drawn. */
private const val FLOOR_M = 3f
private const val WELL_WIDE_M = 2.3f
private const val WATER_M = 2f

/** Someone in a long robe, standing at [foot]. */
private fun DrawScope.person(foot: Offset, high: Float, color: Color) {
    val head = high * 0.075f
    drawCircle(color, head, Offset(foot.x, foot.y - high + head))
    drawPath(Path().apply {
        moveTo(foot.x - high * 0.05f, foot.y - high * 0.83f)
        lineTo(foot.x + high * 0.05f, foot.y - high * 0.83f)
        quadraticTo(foot.x + high * 0.15f, foot.y - high * 0.8f, foot.x + high * 0.14f, foot.y - high * 0.42f)
        lineTo(foot.x + high * 0.17f, foot.y)
        lineTo(foot.x - high * 0.17f, foot.y)
        lineTo(foot.x - high * 0.14f, foot.y - high * 0.42f)
        quadraticTo(foot.x - high * 0.15f, foot.y - high * 0.8f, foot.x - high * 0.05f, foot.y - high * 0.83f)
        close()
    }, color)
}
