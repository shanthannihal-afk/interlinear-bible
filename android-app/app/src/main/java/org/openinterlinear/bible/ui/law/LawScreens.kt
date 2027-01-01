package org.openinterlinear.bible.ui.law

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.NumberFormat
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.IntroRef
import org.openinterlinear.bible.data.Law
import org.openinterlinear.bible.data.Laws
import org.openinterlinear.bible.data.Ref
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.ChoiceChips
import org.openinterlinear.bible.ui.Topic
import org.openinterlinear.bible.ui.guide.BANNER
import org.openinterlinear.bible.ui.guide.RefChips
import org.openinterlinear.bible.ui.theme.CardPair
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.CodexPageTopBar
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.InkCard
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.PageTitle
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.SceneCard
import org.openinterlinear.bible.ui.theme.SectionTitle
import org.openinterlinear.bible.ui.theme.TintCard
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.headingGone
import org.openinterlinear.bible.ui.theme.page
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.verse
import org.openinterlinear.bible.ui.theme.widestWord
import org.openinterlinear.bible.ui.uiLanguage

/** The topic that stands for all of them. */
const val ALL_LAWS = "all"

/** Which laws a list shows. */
private enum class Show { ALL, DO, DONT }

private val Green = Color(0xFF2F6B34)
private val Red = Color(0xFFA3301F)

/** The colour of something to do and of something not to do, as text on the page. */
@Composable
private fun ink(isDo: Boolean) = when {
    Codex.colors.plain -> MaterialTheme.colorScheme.onSurface
    Codex.colors.night -> if (isDo) Color(0xFF9BD29E) else Color(0xFFF0A08F)
    else -> if (isDo) Green else Red
}

/** A tick for something to do, a cross for something not to do; told apart by its shape as well as its colour. */
@Composable
private fun LawMark(isDo: Boolean, modifier: Modifier = Modifier, size: Dp = 26.dp, spoken: Boolean = true) {
    Box(modifier.size(size).background(ink(isDo), CircleShape), contentAlignment = Alignment.Center) {
        Icon(
            painterResource(if (isDo) R.drawable.ic_do else R.drawable.ic_do_not), if (spoken) stringResource(if (isDo) R.string.law_do else R.string.law_dont) else null,
            Modifier.size(size * 0.72f), tint = MaterialTheme.colorScheme.surface,
        )
    }
}

@Composable
private fun laws(container: AppContainer, lang: String): Laws? {
    val laws by produceState<Laws?>(null, lang) { value = container.objects.laws(lang) }
    return laws
}

/** The words of [refs] in the reader's own Bible, or in one that has them. */
@Composable
private fun passages(container: AppContainer, refs: List<IntroRef>): List<String> {
    val settings by container.settings.state.collectAsStateWithLifecycle()
    val lang = uiLanguage()
    val texts by produceState(emptyList<String>(), refs, settings.verseText, lang) {
        value = refs.map { container.repository.passage(it, container.repository.textFor(settings.verseText, Ref.book(it.verseId), lang)) }
    }
    return texts
}

@Composable
private fun Loading(padding: PaddingValues) = Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }

/** The two greatest commandments, the ten, and the doors to all the other laws. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LawScreen(container: AppContainer, onBack: () -> Unit, onOpenVerse: (Int) -> Unit, onCommandment: (Int) -> Unit, onLaws: (topic: String, show: String?) -> Unit, onTablets: () -> Unit) {
    val lang = uiLanguage()
    val laws = laws(container, lang)
    val bar = rememberBarScroll()
    PageScaffold(Modifier.barScroll(bar), topBar = { BackTopBar(stringResource(R.string.law_title), onBack, bar) }) { padding ->
        val all = laws ?: return@PageScaffold Loading(padding)
        val greatest = passages(container, all.greatest)
        val given = passages(container, all.tenRefs)
        val ten = passages(container, all.ten.map { it.verses })
        val type = MaterialTheme.typography
        val quiet = MaterialTheme.colorScheme.onSurfaceVariant
        LazyColumn(contentPadding = padding.page(), verticalArrangement = Arrangement.spacedBy(Codex.space.s)) {
            item { SceneCard(Topic.LAW.scene, picture = BANNER) { Text(all.intro, style = type.bodyMedium) } }
            item {
                val dos = stringResource(R.string.law_all_do)
                val donts = stringResource(R.string.law_all_dont)
                CardPair(
                    widestWord(listOf(dos, donts), type.titleSmall) + 26.dp + Codex.space.m * 3 + Codex.space.s,
                    { DoorCard(true, dos, all.all.count { l -> l.isDo }, it) { onLaws(ALL_LAWS, Show.DO.name) } },
                    { DoorCard(false, donts, all.all.count { l -> !l.isDo }, it) { onLaws(ALL_LAWS, Show.DONT.name) } },
                )
            }
            item { SectionTitle(stringResource(R.string.law_ten), Modifier.padding(top = Codex.space.m)) }
            itemsIndexed(all.tenRefs, key = { i, _ -> "given-$i" }) { i, ref -> VerseCard(ref, given.getOrNull(i), onOpenVerse) }
            item { Pill(stringResource(R.string.law_tablets), onTablets, icon = painterResource(R.drawable.ic_model)) }
            itemsIndexed(all.ten, key = { _, c -> "ten-${c.number}" }) { i, c ->
                InkCard(onClick = { onCommandment(c.number) }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Codex.space.m)) {
                        Tablet(c.number)
                        Column(Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                                Text(c.title, Modifier.weight(1f).semantics { heading() }, style = type.titleMedium)
                                LawMark(c.isDo, size = 22.dp)
                            }
                            Text(ten.getOrNull(i).orEmpty(), Modifier.padding(top = 2.dp), style = type.bodyMedium, color = quiet, maxLines = 4, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.law_greatest), Modifier.padding(top = Codex.space.m)) }
            itemsIndexed(all.greatest, key = { i, _ -> "greatest-$i" }) { i, ref -> VerseCard(ref, greatest.getOrNull(i), onOpenVerse) }
            item { SectionTitle(stringResource(R.string.law_topics), Modifier.padding(top = Codex.space.m)) }
            items(all.topics, key = { it.key }) { t ->
                InkCard(onClick = { onLaws(t.key, null) }) {
                    Text(t.title, Modifier.semantics { heading() }, style = type.titleMedium)
                    FlowRow(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(Codex.space.m), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (isDo in listOf(true, false)) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            LawMark(isDo, size = 18.dp, spoken = false)
                            Text(counted(if (isDo) R.string.law_do_count else R.string.law_dont_count, if (isDo) t.dos else t.donts), style = type.bodyMedium, color = quiet)
                        }
                    }
                }
            }
            translationNote(all, lang)
        }
    }
}

/** A verse in the reader's own Bible; opens it there. */
@Composable
private fun VerseCard(ref: IntroRef, text: String?, onOpenVerse: (Int) -> Unit, modifier: Modifier = Modifier) {
    InkCard(modifier, onClick = { onOpenVerse(ref.verseId) }) {
        Text(text.orEmpty(), style = MaterialTheme.typography.bodyLarge.verse())
        Text(ref.label, Modifier.padding(top = Codex.space.xs), style = MaterialTheme.typography.labelMedium, color = Codex.colors.rubric)
    }
}

@Composable
private fun counted(text: Int, n: Int): String = stringResource(text, NumberFormat.getIntegerInstance(java.util.Locale.ROOT).format(n))

/** One of the two doors to all the laws at once: what to do, or what not to do. */
@Composable
private fun DoorCard(isDo: Boolean, title: String, count: Int, modifier: Modifier, onClick: () -> Unit) {
    TintCard(if (isDo) Green else Red, modifier, onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(Codex.space.s), verticalAlignment = Alignment.CenterVertically) {
            LawMark(isDo, spoken = false)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text("$count", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** The number of a commandment on a small tablet of stone, round at the top. */
@Composable
private fun Tablet(number: Int, modifier: Modifier = Modifier) {
    val plain = Codex.colors.plain
    val shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 5.dp, bottomEnd = 5.dp)
    Box(
        modifier.sizeIn(minWidth = 40.dp, minHeight = 50.dp).background(if (plain) MaterialTheme.colorScheme.onSurface else Color(Topic.LAW.scene.ground), shape).padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text("$number", style = MaterialTheme.typography.titleLarge, color = if (plain) MaterialTheme.colorScheme.surface else Color(0xFFFFF6E6)) }
}

private fun LazyListScope.translationNote(laws: Laws, lang: String) {
    if (lang != "en") item {
        Text(
            stringResource(if (laws.inEnglish) R.string.atlas_in_english else R.string.machine_translated), Modifier.padding(top = Codex.space.s),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary,
        )
    }
}

/** One of the Ten Commandments: its words in the reader's own Bible, and other verses of the Bible on it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommandmentScreen(container: AppContainer, number: Int, onBack: () -> Unit, onOpenVerse: (Int) -> Unit, onCommandment: (Int) -> Unit) {
    val lang = uiLanguage()
    val laws = laws(container, lang)
    val c = laws?.ten?.getOrNull(number - 1)
    val bar = rememberBarScroll()
    val scroll = rememberScrollState()
    PageScaffold(
        Modifier.barScroll(bar),
        topBar = { CodexPageTopBar(stringResource(R.string.law_ten), c?.title.orEmpty(), titleShown = scroll.value > 260, onBack = onBack, scroll = bar) },
    ) { padding ->
        if (c == null) return@PageScaffold Loading(padding)
        val type = MaterialTheme.typography
        Column(Modifier.verticalScroll(scroll).padding(padding).padding(horizontal = Codex.space.l).padding(bottom = Codex.space.xl)) {
            Row(Modifier.padding(top = Codex.space.xs), horizontalArrangement = Arrangement.spacedBy(Codex.space.m)) {
                Tablet(c.number)
                Column(Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        LawMark(c.isDo, size = 18.dp, spoken = false)
                        Text(stringResource(if (c.isDo) R.string.law_do else R.string.law_dont), style = type.labelMedium, color = ink(c.isDo))
                    }
                    PageTitle(c.title)
                }
            }
            Verses(container, null, listOf(c.verses), onOpenVerse)
            Verses(container, R.string.law_again, listOf(c.again), onOpenVerse)
            Verses(container, R.string.law_elsewhere, c.refs, onOpenVerse)
            Verses(container, R.string.law_later, c.later, onOpenVerse)
            FlowRow(Modifier.padding(top = Codex.space.l), horizontalArrangement = Arrangement.spacedBy(Codex.space.s), verticalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                laws.ten.getOrNull(number - 2)?.let { Pill("${it.number}. ${it.title}", { onCommandment(it.number) }, icon = painterResource(R.drawable.ic_previous)) }
                laws.ten.getOrNull(number)?.let { Pill("${it.number}. ${it.title}", { onCommandment(it.number) }, icon = painterResource(R.drawable.ic_next), emphasized = true) }
            }
        }
    }
}

/** Verses under a [title], each in the words of the reader's own Bible. */
@Composable
private fun Verses(container: AppContainer, title: Int?, refs: List<IntroRef>, onOpenVerse: (Int) -> Unit) {
    val texts = passages(container, refs)
    if (title != null) SectionTitle(stringResource(title), Modifier.padding(top = Codex.space.l))
    refs.forEachIndexed { i, ref -> VerseCard(ref, texts.getOrNull(i), onOpenVerse, Modifier.padding(top = if (title == null) Codex.space.m else Codex.space.s)) }
}

/** The laws of one topic, or of all of them ([ALL_LAWS]): what to do first, then what not to do. */
@Composable
fun LawsScreen(container: AppContainer, topic: String, show: String?, onBack: () -> Unit, onOpenVerse: (Int) -> Unit, onCalendar: () -> Unit) {
    val lang = uiLanguage()
    val laws = laws(container, lang)
    var shown by rememberSaveable { mutableStateOf(Show.entries.firstOrNull { it.name == show } ?: Show.ALL) }
    val bar = rememberBarScroll()
    val list = rememberLazyListState()
    val one = laws?.topic(topic)
    val title = one?.title ?: stringResource(R.string.law_topics)
    PageScaffold(Modifier.barScroll(bar), topBar = { CodexPageTopBar(stringResource(R.string.law_title), title, titleShown = list.headingGone(), onBack = onBack, scroll = bar) }) { padding ->
        val all = laws ?: return@PageScaffold Loading(padding)
        val topics = one?.let(::listOf) ?: all.topics
        fun List<Law>.of(isDo: Boolean) = filter { it.isDo == isDo }
        val dos = topics.sumOf { it.dos }
        val donts = topics.sumOf { it.donts }
        LazyColumn(state = list, contentPadding = padding.page()) {
            item {
                PageTitle(title)
                Box(Modifier.padding(top = Codex.space.xs)) {
                    ChoiceChips(
                        listOf(Show.ALL to "${stringResource(R.string.law_both)} (${dos + donts})", Show.DO to "${stringResource(R.string.law_do)} ($dos)", Show.DONT to "${stringResource(R.string.law_dont)} ($donts)"),
                        shown,
                    ) { shown = it }
                }
                if (topic == "time") Pill(stringResource(R.string.law_calendar), onCalendar, Modifier.padding(top = Codex.space.xs), icon = painterResource(R.drawable.ic_moon))
            }
            for (t in topics) {
                val parts = listOf(true, false).filter { shown == Show.ALL || (shown == Show.DO) == it }.map { it to t.laws.of(it) }.filter { it.second.isNotEmpty() }
                if (one == null && parts.isNotEmpty()) item(key = t.key) { SectionTitle(t.title, Modifier.padding(top = Codex.space.l)) }
                for ((isDo, some) in parts) {
                    if (one != null) item(key = "$isDo") { Eyebrow(stringResource(if (isDo) R.string.law_do else R.string.law_dont), Modifier.padding(top = Codex.space.l), color = ink(isDo)) }
                    items(some) { LawRow(container, it, onOpenVerse) }
                }
            }
            translationNote(all, lang)
        }
    }
}

/** A law: its short name, and under it the words of its first verses in the reader's own Bible. */
@Composable
private fun LawRow(container: AppContainer, law: Law, onOpenVerse: (Int) -> Unit) {
    val words = passages(container, law.refs.take(1)).firstOrNull()
    Row(Modifier.padding(top = Codex.space.l), horizontalArrangement = Arrangement.spacedBy(Codex.space.m)) {
        LawMark(law.isDo)
        Column(Modifier.weight(1f)) {
            Text(law.text, Modifier.padding(top = 1.dp), style = MaterialTheme.typography.titleMedium)
            // Two lines of room until the words are there, so that the list does not jump.
            Text(
                words.orEmpty(), Modifier.padding(top = 4.dp).clickable { onOpenVerse(law.refs.first().verseId) }, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, minLines = if (words == null) 3 else 1, maxLines = 5, overflow = TextOverflow.Ellipsis,
            )
            RefChips(law.refs, onOpenVerse)
        }
    }
}
