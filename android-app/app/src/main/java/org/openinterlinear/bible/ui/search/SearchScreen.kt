package org.openinterlinear.bible.ui.search

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.produceState
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.openinterlinear.bible.data.Page
import org.openinterlinear.bible.ui.Topic
import org.openinterlinear.bible.ui.map.RecordKind
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import org.openinterlinear.bible.ui.theme.InkCard
import org.openinterlinear.bible.data.TypedReference
import org.openinterlinear.bible.data.Ref
import org.openinterlinear.bible.data.Book
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.SearchHit
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.LinkText
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.Rule
import org.openinterlinear.bible.ui.theme.SegmentedToggle
import org.openinterlinear.bible.ui.theme.verse
import org.openinterlinear.bible.ui.uiLanguage
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.SectionTitle

private data class ResultRow(val hit: SearchHit, val reference: String)

/** Example searches, one of each kind the search understands. */
private val EXAMPLES = listOf("H430", "G26", "λόγος", "שָׁלוֹם")

@Composable
fun SearchScreen(
    container: AppContainer,
    initialQuery: String,
    onBack: (() -> Unit)?,
    onOpen: (verseId: Int) -> Unit,
    onOpenChapter: (book: Int, chapter: Int) -> Unit,
    onPage: (route: String) -> Unit,
) {
    val settings by container.settings.state.collectAsStateWithLifecycle()
    val recent by container.settings.recentSearches.collectAsStateWithLifecycle()
    val lang = uiLanguage()
    var input by rememberSaveable { mutableStateOf(initialQuery) }
    var submitted by rememberSaveable { mutableStateOf(initialQuery) }
    var testament by rememberSaveable { mutableStateOf("ALL") }
    var results by remember { mutableStateOf<List<ResultRow>?>(null) }
    var searching by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    // Book names in the app's language, and in English for readers who know those.
    val books by produceState(emptyList<Book>(), lang) { value = container.repository.books(lang) }
    val english by produceState(emptyList<Book>()) { value = container.repository.books("en") }
    fun placeIn(text: String) = if (books.isEmpty() || english.isEmpty()) null else
        TypedReference.parse(text, listOf(books.map { it.name }, english.map { it.name }), books.map { it.chapters })
    fun open(place: TypedReference) =
        if (place.verse > 0) onOpen(Ref.id(place.book, place.chapter, place.verse)) else onOpenChapter(place.book, place.chapter)
    val place = remember(input, books, english) { placeIn(input) }
    // What the app itself has about it, already while it is typed: the screens by their titles, and all their pages.
    val topics = Topic.entries.map { Page(it.route, Page.Kind.TOPIC, stringResource(it.title), stringResource(it.note)) } +
        RecordKind.entries.map { Page("records/${it.key}", Page.Kind.TOPIC, stringResource(it.title), stringResource(it.short)) } +
        Page("landmarks", Page.Kind.TOPIC, stringResource(R.string.landmarks_title), stringResource(R.string.landmarks_short)) +
        Page("plans", Page.Kind.TOPIC, stringResource(R.string.plans_title), "") +
        Page("bibles", Page.Kind.TOPIC, stringResource(R.string.bibles_title), "") +
        Page("report", Page.Kind.TOPIC, stringResource(R.string.report_title), stringResource(R.string.support)) +
        Page("terms", Page.Kind.TOPIC, stringResource(R.string.terms_title), "") +
        Page("privacy", Page.Kind.TOPIC, stringResource(R.string.privacy_title), "")
    val pages by produceState(emptyList<Page>(), input, lang) {
        value = if (input.isBlank()) emptyList() else withContext(Dispatchers.Default) { Page.find(topics + container.pages.pages(lang), input) }
    }
    var allPages by rememberSaveable(input) { mutableStateOf(false) }
    val openPage = { p: Page ->
        container.settings.addRecentSearch(input)
        keyboard?.hide()
        onPage(p.route)
    }
    val submit: (String) -> Unit = { q ->
        input = q
        keyboard?.hide()
        val to = placeIn(q)
        // "John 3:16" goes straight there; anything else is searched for.
        if (to != null && to.exact) {
            container.settings.addRecentSearch(q)
            open(to)
        } else {
            submitted = q
        }
    }

    LaunchedEffect(submitted, testament, settings.verseText, settings.ntText, lang) {
        if (submitted.isBlank()) { results = null; return@LaunchedEffect }
        searching = true
        container.settings.addRecentSearch(submitted)
        val within = when (testament) {
            "OT" -> 1..39
            "NT" -> 40..66
            else -> 1..66
        }
        results = container.repository.search(submitted, settings, within, lang = lang).map {
            ResultRow(it, container.repository.reference(it.verseId, lang))
        }
        searching = false
    }

    val bar = rememberBarScroll()
    PageScaffold(
        Modifier.barScroll(bar),
        topBar = { BackTopBar(stringResource(R.string.action_search), onBack, bar, eyebrow = stringResource(R.string.app_name)) },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = Codex.space.l, vertical = Codex.space.s),
                singleLine = true,
                shape = Codex.pill,
                placeholder = { Text(stringResource(R.string.search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (input.isNotEmpty()) {
                        IconButton(onClick = { input = ""; submitted = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.clear))
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit(input) }),
            )
            if (searching) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Codex.colors.gold)
            place?.let { PlaceCard(container, it, books, settings.verseText) { open(it) } }
            val rows = results
            if (rows == null) {
                // Coming back to a search, its results load again: no start page in between.
                if (pages.isNotEmpty()) LazyColumn { pages(pages, allPages, { allPages = true }, openPage) }
                else if (submitted.isBlank()) {
                    val john = books.getOrNull(42)?.name?.let { "$it 3:16" }
                    StartPage(listOfNotNull(john, stringResource(R.string.search_word)) + EXAMPLES, recent, onPick = submit, onClear = container.settings::clearRecentSearches)
                }
            } else {
                val shown = rows
                // Word searches mark the word in each verse; Strong's and Hebrew/Greek searches
                // find verses by their original words, so there is nothing to mark.
                val mark = submitted.trim().takeIf { q -> q.none { it in 'Ͱ'..'Ͽ' || it in 'ἀ'..'῿' || it in '֐'..'׿' } && !STRONGS_LIKE.matches(q) }
                val markStyle = SpanStyle(fontWeight = FontWeight.Bold, background = MaterialTheme.colorScheme.secondaryContainer)
                LazyColumn {
                pages(pages, allPages, { allPages = true }, openPage)
                item {
                    // Filtering happens in the search itself, so a common word still finds
                    // New Testament verses beyond the first 500 of the whole Bible.
                    SegmentedToggle(
                        listOf(
                            "ALL" to stringResource(R.string.saved_all),
                            "OT" to stringResource(R.string.testament_old),
                            "NT" to stringResource(R.string.testament_new),
                        ),
                        testament,
                        { testament = it },
                        Modifier.fillMaxWidth().padding(horizontal = Codex.space.l, vertical = Codex.space.xs),
                    )
                }
                item { Text(
                    when {
                        shown.isEmpty() -> stringResource(R.string.search_none)
                        rows.size >= 500 -> stringResource(R.string.search_first_500)
                        else -> pluralStringResource(R.plurals.search_count, shown.size, shown.size)
                    },
                    Modifier.padding(horizontal = Codex.space.l, vertical = Codex.space.s),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ) }
                    items(shown, key = { it.hit.verseId }) { row ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onOpen(row.hit.verseId) }
                                .padding(horizontal = Codex.space.l, vertical = Codex.space.m),
                        ) {
                            Text(row.reference, style = MaterialTheme.typography.titleSmall, color = Codex.colors.rubric)
                            Text(
                                highlight(row.hit.text, mark, markStyle),
                                style = MaterialTheme.typography.bodyMedium.verse(),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Rule(Modifier.padding(horizontal = Codex.space.l))
                    }
                }
            }
        }
    }
}

/** How many pages are listed before "See all". */
private const val FEW_PAGES = 3

@get:DrawableRes
private val Page.Kind.icon get() = when (this) {
    Page.Kind.TOPIC -> R.drawable.ic_layers
    Page.Kind.PERSON -> R.drawable.ic_person
    Page.Kind.OBJECT -> R.drawable.ic_model
    Page.Kind.RECORD, Page.Kind.PLACE -> R.drawable.ic_globe
    Page.Kind.JOURNEY -> R.drawable.ic_walk
    Page.Kind.LAW -> R.drawable.ic_checklist
    Page.Kind.FIND -> R.drawable.ic_picture
    Page.Kind.EVIDENCE, Page.Kind.GUIDE -> R.drawable.ic_book
}

/** The pages of the app about what is looked for, above the verses. */
private fun LazyListScope.pages(found: List<Page>, all: Boolean, onAll: () -> Unit, onOpen: (Page) -> Unit) {
    if (found.isEmpty()) return
    item(key = "pages") { Eyebrow(stringResource(R.string.search_pages), Modifier.padding(horizontal = Codex.space.l, vertical = Codex.space.xs)) }
    items(if (all) found.take(100) else found.take(FEW_PAGES)) { p ->
        Row(
            Modifier.fillMaxWidth().clickable { onOpen(p) }.heightIn(min = 56.dp).padding(horizontal = Codex.space.l, vertical = Codex.space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(p.kind.icon), contentDescription = null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f).padding(horizontal = Codex.space.m)) {
                Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (p.about.isNotEmpty()) Text(p.about, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
    if (!all && found.size > FEW_PAGES) item(key = "all pages") {
        LinkText("${stringResource(R.string.see_all)} (${minOf(found.size, 100)})", onAll, Modifier.padding(horizontal = Codex.space.l))
    }
    item(key = "after pages") { Rule(Modifier.padding(horizontal = Codex.space.l, vertical = Codex.space.s)) }
}

private val STRONGS_LIKE = Regex("""^[GHgh]\d+[A-Za-z]?$""")

/** [text] with every occurrence of [term] (ignoring case) in [style]. */
private fun highlight(text: String, term: String?, style: SpanStyle): AnnotatedString {
    if (term.isNullOrEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        var from = 0
        while (true) {
            val at = text.indexOf(term, from, ignoreCase = true)
            if (at < 0) break
            append(text.substring(from, at))
            withStyle(style) { append(text.substring(at, at + term.length)) }
            from = at + term.length
        }
        append(text.substring(from))
    }
}

/** The place in the Bible that was typed, with the start of its text; tap to read it. */
@Composable
private fun PlaceCard(container: AppContainer, place: TypedReference, books: List<Book>, verseText: String, onOpen: () -> Unit) {
    val id = Ref.id(place.book, place.chapter, place.verse.coerceAtLeast(1))
    val lang = uiLanguage()
    val text by produceState<String?>(null, id, verseText, lang) {
        value = container.repository.verses(listOf(id), verseText, lang).firstOrNull()?.text
    }
    InkCard(Modifier.fillMaxWidth().padding(horizontal = Codex.space.l, vertical = Codex.space.xs), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "${books[place.book - 1].name} ${place.chapter}" + if (place.verse > 0) ":${place.verse}" else "",
                    style = MaterialTheme.typography.titleMedium,
                    color = Codex.colors.rubric,
                )
                text?.let { Text(it, style = MaterialTheme.typography.bodyMedium.verse(), maxLines = 2, overflow = TextOverflow.Ellipsis) }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.open),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Before a search: what can be searched, with examples, and recent searches. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StartPage(examples: List<String>, recent: List<String>, onPick: (String) -> Unit, onClear: () -> Unit) {
    LazyColumn(Modifier.padding(horizontal = Codex.space.l)) {
        item {
            Text(
                stringResource(R.string.search_help),
                Modifier.padding(vertical = Codex.space.s),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SectionTitle(stringResource(R.string.search_try), Modifier.padding(top = Codex.space.m))
            FlowRow(Modifier.padding(top = Codex.space.s), horizontalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                for (e in examples) SuggestionChip(onClick = { onPick(e) }, label = { Text(e) }, shape = Codex.pill)
            }
        }
        if (recent.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth().padding(top = Codex.space.l), verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle(stringResource(R.string.recent_searches), Modifier.weight(1f))
                    LinkText(stringResource(R.string.clear), onClear)
                }
            }
            items(recent, key = { it }) { q ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPick(q) }.padding(vertical = Codex.space.m),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(q, Modifier.padding(start = Codex.space.m), style = MaterialTheme.typography.bodyLarge)
                }
                Rule()
            }
        }
    }
}
