package org.openinterlinear.bible.ui.family

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.max
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Book
import org.openinterlinear.bible.data.Family
import org.openinterlinear.bible.data.GuideArticle
import org.openinterlinear.bible.data.Kin
import org.openinterlinear.bible.data.Person
import org.openinterlinear.bible.data.Ref
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.Topic
import org.openinterlinear.bible.ui.articleLook
import org.openinterlinear.bible.ui.lineLook
import org.openinterlinear.bible.ui.guide.BANNER
import org.openinterlinear.bible.ui.theme.EmblemCard
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.SceneCard
import org.openinterlinear.bible.ui.guide.RefChips
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.InkCard
import org.openinterlinear.bible.ui.theme.LeafCard
import org.openinterlinear.bible.ui.theme.LinkText
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.page
import org.openinterlinear.bible.ui.uiLanguage
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.CodexPageTopBar
import org.openinterlinear.bible.ui.theme.PageTitle
import org.openinterlinear.bible.ui.theme.headingGone
import androidx.compose.foundation.lazy.rememberLazyListState
import org.openinterlinear.bible.ui.theme.SectionTitle

/** The search box's place in the family page's list: after the introduction and the tree. */
private const val SEARCH_BOX = 2

/** Adam and Eve's family: the tree, finding someone, the family lines and articles. */
@Composable
fun FamilyScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onTree: () -> Unit,
    onPerson: (Int) -> Unit,
    onLine: (String) -> Unit,
    onArticle: (String) -> Unit,
) {
    val lang = uiLanguage()
    val family by produceState<Family?>(null, lang) { value = container.family.family(lang) }
    val articles by produceState(emptyList<GuideArticle>(), lang) { value = container.repository.guide(lang, family = true) }
    var query by rememberSaveable { mutableStateOf("") }
    val bar = rememberBarScroll()
    PageScaffold(Modifier.barScroll(bar), topBar = { BackTopBar(stringResource(R.string.family_title), onBack, bar) }) { padding ->
        val f = family ?: return@PageScaffold Loading(padding)
        val names = rememberNames(f)
        val list = rememberLazyListState()
        // The keyboard would cover the search box and what it finds: while typing, the box is at the top.
        var searching by remember { mutableStateOf(false) }
        LaunchedEffect(searching) { if (searching) list.animateScrollToItem(SEARCH_BOX) }
        LazyColumn(
            Modifier.imePadding(),
            state = list,
            contentPadding = padding.page(),
            verticalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            item {
                val placed = f.people.count { it.placed }
                val generations = f.people.filter { it.placed }.maxOfOrNull { it.generation } ?: 0
                SceneCard(Topic.FAMILY.scene, picture = BANNER) {
                    Text(stringResource(R.string.family_intro, placed, generations), style = MaterialTheme.typography.bodyMedium)
                }
            }
            item {
                LeafCard(Modifier.fillMaxWidth(), onClick = onTree, accent = Codex.colors.rubric) {
                    TreePreview(f, Modifier.fillMaxWidth().height(150.dp).padding(bottom = Codex.space.m))
                    Text(stringResource(R.string.family_tree_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.family_tree_caption),
                        Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                OutlinedTextField(
                    query,
                    { query = it },
                    Modifier.fillMaxWidth().padding(top = Codex.space.s).onFocusChanged { searching = it.isFocused },
                    placeholder = { Text(stringResource(R.string.family_search_hint)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = if (query.isEmpty()) null else ({
                        IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, stringResource(R.string.family_clear)) }
                    }),
                    singleLine = true,
                    shape = Codex.pill,
                )
            }
            if (query.isNotBlank()) item { SearchResults(f, names, query) { onPerson(it.id) } }
            item { SectionTitle(stringResource(R.string.family_lines), Modifier.padding(top = Codex.space.m)) }
            items(f.lines, key = { it.key }) { line ->
                EmblemCard(lineLook(line.key), onClick = { onLine(line.key) }) {
                    Text(line.title, style = MaterialTheme.typography.titleSmall)
                    val ends = listOf(line.people.first(), line.people.last()).map { names[f[it]] }
                    Text(
                        // "Adam to Noah" is often the line's own title (in Spanish spelled Adán, on the tree Adam).
                        if (ends.all { name -> line.title.split(' ').any { it.startsWith(name.take(2)) } }) stringResource(R.string.family_line_count, line.people.size)
                        else stringResource(R.string.family_line_span, ends[0], ends[1], line.people.size),
                        Modifier.padding(top = 2.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = Codex.colors.rubric,
                    )
                    line.note?.let {
                        Text(it, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (articles.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.family_articles), Modifier.padding(top = Codex.space.m)) }
                items(articles, key = { it.key }) { a ->
                    EmblemCard(articleLook(a.key), onClick = { onArticle(a.key) }) {
                        Text(a.title, style = MaterialTheme.typography.titleSmall)
                        Text(a.summary, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                Text(
                    stringResource(R.string.family_source),
                    Modifier.padding(top = Codex.space.l),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** The whole tree in miniature: every line, the line to Jesus on top. */
@Composable
private fun TreePreview(family: Family, modifier: Modifier = Modifier) {
    val colors = treeColors()
    val placed = remember(family) { family.people.filter { it.placed } }
    val description = stringResource(R.string.family_tree_title)
    Canvas(modifier.clip(MaterialTheme.shapes.medium).semantics { contentDescription = description }) {
        val maxX = placed.maxOf { it.x } + 1
        val maxY = placed.maxOf { it.y } + 1
        val sx = size.width / maxX
        val sy = size.height / maxY
        fun at(p: Person) = Offset((p.x + 0.5f) * sx, (p.y + 0.5f) * sy)
        val w = max(0.6f, 0.5.dp.toPx())
        for (onLine in listOf(false, true)) {
            for (p in placed) {
                val parent = p.parent?.let { family.find(it) } ?: continue
                if ((p.onLine && parent.onLine) != onLine) continue
                val a = at(parent)
                val b = at(p)
                val color = if (onLine) colors.line else colors.branch(p.branch).copy(alpha = 0.55f)
                val width = if (onLine) 2.5.dp.toPx() else w
                val my = a.y + sy / 2
                drawLine(color, a, Offset(a.x, my), width, StrokeCap.Round)
                drawLine(color, Offset(a.x, my), Offset(b.x, my), width)
                drawLine(color, Offset(b.x, my), b, width, StrokeCap.Round)
            }
        }
    }
}

/** One person: who they were, their family, the line back to Adam, and the verses that name them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonScreen(
    container: AppContainer,
    id: Int,
    onBack: () -> Unit,
    onPerson: (Int) -> Unit,
    onTree: (Int) -> Unit,
    onLine: (String) -> Unit,
    onOpenVerse: (Int) -> Unit,
) {
    val lang = uiLanguage()
    val family by produceState<Family?>(null, lang) { value = container.family.family(lang) }
    val verses by produceState(emptyList<Int>(), id) { value = container.family.verses(id) }
    val books by produceState(emptyList<Book>(), lang) { value = container.repository.books(lang) }
    var allVerses by rememberSaveable(id) { mutableStateOf(false) }
    var allAncestors by rememberSaveable(id) { mutableStateOf(false) }
    val f = family
    val p = f?.find(id)
    val names = f?.let { rememberNames(it) }
    val bar = rememberBarScroll()
    val listState = rememberLazyListState()
    PageScaffold(
        Modifier.barScroll(bar),
        topBar = {
            CodexPageTopBar(
                section = stringResource(R.string.family_title),
                title = if (p != null && names != null) names[p] else "",
                // The name is the heading of the first card.
                titleShown = listState.headingGone(56.dp),
                onBack = onBack,
                scroll = bar,
            )
        },
    ) { padding ->
        if (f == null || p == null || names == null) return@PageScaffold Loading(padding)
        // Years: life, reign, and the year from Adam.
        val facts = buildList {
            p.kingdom?.let { k -> reignText(p)?.let { add(kingdomText(k) + " · " + it) } }
            p.lived?.let { add(stringResource(R.string.family_lived, it)) }
            p.fatherAt?.let { age ->
                val next = f.children(p.id).map { f[it.child] }.firstOrNull { it.onLine && (it.line and p.line and 6) != 0 }
                    ?: f.children(p.id).map { f[it.child] }.firstOrNull { it.onLine }
                add(if (next != null) stringResource(R.string.family_father_at, age, names[next]) else stringResource(R.string.family_father_at_any, age))
            }
            p.bornAm?.let { add(stringResource(R.string.family_born_am, it)) }
        }
        val colors = treeColors()
        LazyColumn(
            state = listState,
            contentPadding = padding.page(),
            verticalArrangement = Arrangement.spacedBy(Codex.space.s),
        ) {
            item {
                LeafCard(Modifier.fillMaxWidth(), accent = if (p.onLine) colors.line else colors.branch(p.branch)) {
                    Text(names[p], Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                    if (names[p] != p.englishName && !p.unnamed) {
                        Text(p.englishName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    p.aka?.let {
                        Text(stringResource(R.string.family_aka, it), Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val tags = buildList {
                        if (p.sex == 'g') add(stringResource(R.string.family_people_group))
                        p.role?.let { roleText(it) }?.let { add(it) }
                        p.tribe?.let { t -> f.find(t) }?.takeIf { it.id != p.id }?.let { add(stringResource(R.string.family_tribe, names[it])) }
                        if (p.placed) add(branchText(p.branch))
                        if (p.placed) add(stringResource(R.string.family_generation, p.generation))
                    }
                    Text(tags.joinToString(" · "), Modifier.padding(top = Codex.space.s), style = MaterialTheme.typography.labelMedium,
                        color = Codex.colors.rubric)
                    if (p.onLine) {
                        Text(
                            buildList {
                                add(stringResource(R.string.family_on_line))
                                if ((p.line and 2) != 0) add(stringResource(R.string.family_in_matthew))
                                if ((p.line and 4) != 0) add(stringResource(R.string.family_in_luke))
                            }.joinToString(" · "),
                            Modifier.padding(top = 4.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = colors.line,
                        )
                    }
                    p.brief?.let {
                        Text(it, Modifier.padding(top = Codex.space.s), style = MaterialTheme.typography.bodyLarge)
                        if (p.briefInEnglish) {
                            Text(stringResource(R.string.family_brief_english), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                    if (!p.placed) {
                        Text(stringResource(R.string.family_not_on_tree), Modifier.padding(top = Codex.space.s),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(Modifier.padding(top = Codex.space.m), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (p.placed) Pill(stringResource(R.string.family_show_on_tree), { onTree(p.id) }, icon = painterResource(R.drawable.ic_tree), emphasized = true)
                        p.firstVerse?.let { v -> Pill(verseLabel(v, books), { onOpenVerse(v) }) }
                    }
                }
            }

            if (facts.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.family_years), Modifier.padding(top = Codex.space.m)) }
                items(facts) { Text(it, style = MaterialTheme.typography.bodyLarge) }
                if (p.bornAm != null || p.fatherAt != null) {
                    item {
                        Text(stringResource(R.string.family_years_note), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            p.found?.let { key -> f.foundNote(key) }?.let { note ->
                item {
                    InkCard(Modifier.padding(top = Codex.space.s)) {
                        Eyebrow(stringResource(R.string.family_found), color = Codex.colors.gold)
                        Text(note, Modifier.padding(top = Codex.space.s), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Family.
            // Someone whose line is not recorded is no parent and no child, though the tree joins them.
            val (distant, parents) = f.parents(p.id).partition { it.distant }
            val spouses = f.spouses(p.id)
            val (descendants, children) = f.children(p.id).partition { it.distant }
            val siblings = f.siblings(p.id)
            if (parents.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.family_parents), Modifier.padding(top = Codex.space.m)) }
                items(parents, key = { "p" + it.parent }) { k -> PersonRow(f[k.parent], names, onPerson, kinNote(k)) }
            }
            if (distant.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.family_ancestor), Modifier.padding(top = Codex.space.m)) }
                items(distant, key = { "a" + it.parent }) { k -> PersonRow(f[k.parent], names, onPerson, kinNote(k)) }
            }
            if (spouses.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.family_spouses), Modifier.padding(top = Codex.space.m)) }
                items(spouses, key = { "s" + it.first.id }) { (s, _) -> PersonRow(s, names, onPerson) }
            }
            if (children.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.family_children, children.size), Modifier.padding(top = Codex.space.m)) }
                item { PeopleChips(children.map { f[it.child] }, names, onPerson) }
            }
            if (descendants.isNotEmpty()) {
                item {
                    SectionTitle(stringResource(R.string.family_descendants, descendants.size), Modifier.padding(top = Codex.space.m))
                    Text(stringResource(R.string.family_kin_distant), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                item { PeopleChips(descendants.map { f[it.child] }, names, onPerson) }
            }
            if (siblings.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.family_siblings, siblings.size), Modifier.padding(top = Codex.space.m)) }
                item { PeopleChips(siblings, names, onPerson) }
            }

            // Back to Adam, along the tree.
            val ancestors = f.ancestors(p.id)
            if (ancestors.size > 1) {
                item { SectionTitle(stringResource(R.string.family_from_adam, ancestors.size), Modifier.padding(top = Codex.space.m)) }
                item {
                    val shown = if (allAncestors || ancestors.size <= 9) ancestors else ancestors.take(3) + listOf(null) + ancestors.takeLast(5)
                    FlowRow(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        shown.forEachIndexed { n, a ->
                            if (a == null) {
                                Text("… ›", Modifier.clip(MaterialTheme.shapes.small).clickable { allAncestors = true }.padding(4.dp),
                                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            } else {
                                Text(
                                    names[a] + if (n < shown.lastIndex) " ›" else "",
                                    Modifier.clip(MaterialTheme.shapes.small).clickable { onPerson(a.id) }.padding(4.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (a.onLine) colors.line else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // Family lines that include them.
            val lines = f.lines.filter { p.id in it.people }
            if (lines.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.family_in_lines), Modifier.padding(top = Codex.space.m)) }
                items(lines, key = { "l" + it.key }) { l -> LinkText(l.title, { onLine(l.key) }) }
            }

            if (verses.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.family_verses, verses.size), Modifier.padding(top = Codex.space.m)) }
                item {
                    val shown = if (allVerses) verses else verses.take(24)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (v in shown) AssistChip(onClick = { onOpenVerse(v) }, label = { Text(verseLabel(v, books)) })
                    }
                    if (shown.size < verses.size) LinkText(stringResource(R.string.family_show_all, verses.size), { allVerses = true })
                }
            }
        }
    }
}

private fun verseLabel(verseId: Int, books: List<Book>): String {
    val book = books.getOrNull(Ref.book(verseId) - 1)?.name ?: ""
    return "$book ${Ref.chapter(verseId)}:${Ref.verse(verseId)}"
}

@Composable
private fun kinNote(k: Kin): String? = when {
    k.uncertain -> stringResource(R.string.family_kin_uncertain)
    k.distant -> stringResource(R.string.family_kin_distant)
    else -> null
}

/** A person as a tappable row: name, English name, what they were. */
@Composable
private fun PersonRow(p: Person, names: PersonNames, onPerson: (Int) -> Unit, note: String? = null) {
    val colors = treeColors()
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { onPerson(p.id) }.heightIn(min = 48.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(10.dp)) { drawCircle(if (p.onLine) colors.line else colors.branch(p.branch)) }
        Column(Modifier.weight(1f).padding(start = Codex.space.m)) {
            Text(names[p], style = MaterialTheme.typography.titleSmall)
            val sub = listOfNotNull(p.englishName.takeIf { it != names[p] && !p.unnamed }, note, p.brief).joinToString(" · ")
            if (sub.isNotEmpty()) {
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeopleChips(people: List<Person>, names: PersonNames, onPerson: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (c in people) AssistChip(onClick = { onPerson(c.id) }, label = { Text(names[c]) })
    }
}

/**
 * A family line in order. Lines with ages (Adam to Abraham) get a chart of the lifetimes,
 * counted in years from Adam; lists of kings give their reigns.
 */
@Composable
fun LineScreen(
    container: AppContainer,
    key: String,
    onBack: () -> Unit,
    onPerson: (Int) -> Unit,
    onTree: (Int) -> Unit,
    onOpenVerse: (Int) -> Unit,
) {
    val lang = uiLanguage()
    val family by produceState<Family?>(null, lang) { value = container.family.family(lang) }
    val f = family
    val line = f?.lines?.firstOrNull { it.key == key }
    val bar = rememberBarScroll()
    val listState = rememberLazyListState()
    PageScaffold(
        Modifier.barScroll(bar),
        topBar = {
            CodexPageTopBar(stringResource(R.string.family_title), line?.title.orEmpty(), listState.headingGone(), onBack, bar)
        },
    ) { padding ->
        if (f == null || line == null) return@PageScaffold Loading(padding)
        val names = rememberNames(f)
        val colors = treeColors()
        val people = line.people.map { f[it] }
        LazyColumn(
            state = listState,
            contentPadding = padding.page(),
        ) {
            item {
                PageTitle(line.title, Modifier.padding(top = Codex.space.xs, bottom = Codex.space.s))
                line.note?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                RefChips(line.refs, onOpenVerse, Modifier.padding(top = Codex.space.s))
                people.lastOrNull { it.placed }?.let { last ->
                    Pill(stringResource(R.string.family_show_on_tree), { onTree(last.id) }, Modifier.padding(top = Codex.space.m),
                        icon = painterResource(R.drawable.ic_tree))
                }
            }
            val lives = people.filter { it.bornAm != null && it.lived != null }
            if (lives.size >= 3) {
                item { SectionTitle(stringResource(R.string.family_lifetimes), Modifier.padding(top = Codex.space.l, bottom = Codex.space.s)) }
                item { Lifetimes(lives, names, colors.line) }
            }
            item { SectionTitle(stringResource(R.string.family_people_in_order, people.size), Modifier.padding(top = Codex.space.l, bottom = Codex.space.xs)) }
            itemsIndexed(people, key = { n, p -> "$n-${p.id}" }) { n, p ->
                Row(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { onPerson(p.id) }.heightIn(min = 48.dp).padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${n + 1}", Modifier.width(32.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (p.king) {
                        Canvas(Modifier.size(14.dp)) {
                            val k = colors.kingdom(p.kingdom)
                            drawRoundRect(k, Offset(0f, size.height * 0.35f), Size(size.width, size.height * 0.65f), CornerRadius(2.dp.toPx()))
                        }
                    }
                    Column(Modifier.weight(1f).padding(start = if (p.king) Codex.space.s else 0.dp)) {
                        Text(names[p], style = MaterialTheme.typography.titleSmall)
                        val sub = listOfNotNull(
                            p.englishName.takeIf { it != names[p] && !p.unnamed },
                            reignText(p),
                            p.lived?.let { stringResource(R.string.family_lived_short, it) },
                        ).joinToString(" · ")
                        if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (p.found != null) {
                        Text(
                            stringResource(R.string.family_found_badge),
                            Modifier.padding(start = Codex.space.s),
                            style = MaterialTheme.typography.labelSmall,
                            color = Codex.colors.gold,
                        )
                    }
                }
            }
        }
    }
}

/** Lifetimes as bars along the years from Adam, so you can see who was alive at once. */
@Composable
private fun Lifetimes(people: List<Person>, names: PersonNames, color: Color) {
    val end = people.maxOf { it.bornAm!! + it.lived!! }
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    val label = MaterialTheme.typography.labelMedium
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (p in people) {
            val from = p.bornAm!!
            val to = from + p.lived!!
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(names[p], Modifier.width(96.dp), style = label, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Canvas(Modifier.weight(1f).height(14.dp)) {
                    drawRoundRect(track, cornerRadius = CornerRadius(size.height / 2))
                    val x0 = size.width * from / end
                    val x1 = size.width * to / end
                    drawRoundRect(color, Offset(x0, 0f), Size(x1 - x0, size.height), CornerRadius(size.height / 2))
                }
                Text("$from–$to", Modifier.width(80.dp).padding(start = 6.dp), style = MaterialTheme.typography.labelSmall, color = muted)
            }
        }
        Text(stringResource(R.string.family_lifetimes_note), style = MaterialTheme.typography.bodySmall, color = muted)
    }
}

@Composable
private fun Loading(padding: PaddingValues) {
    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}
