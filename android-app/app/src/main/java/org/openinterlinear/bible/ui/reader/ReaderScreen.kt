package org.openinterlinear.bible.ui.reader

import org.openinterlinear.bible.ui.rememberToday
import org.openinterlinear.bible.data.Position
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import org.openinterlinear.bible.data.BSB_NAME
import org.openinterlinear.bible.data.Book
import org.openinterlinear.bible.data.BookSection
import org.openinterlinear.bible.data.ReadingPlan
import org.openinterlinear.bible.data.readingLabel
import org.openinterlinear.bible.data.today
import org.openinterlinear.bible.ui.books.ChapterSheet
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.CodexTopBar
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.LeafCard
import org.openinterlinear.bible.ui.theme.LinkText
import org.openinterlinear.bible.ui.theme.OPEN_BOOK
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.Rule
import org.openinterlinear.bible.ui.theme.bookAccent
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.CrossRef
import org.openinterlinear.bible.data.Mark
import org.openinterlinear.bible.data.Ref
import org.openinterlinear.bible.data.Settings
import org.openinterlinear.bible.data.Shown
import org.openinterlinear.bible.data.Verse
import org.openinterlinear.bible.data.Word
import org.openinterlinear.bible.speech.rememberSpeaker
import org.openinterlinear.bible.text.Display
import org.openinterlinear.bible.ui.languageName
import org.openinterlinear.bible.ui.theme.verse
import org.openinterlinear.bible.ui.uiLanguage
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.barScroll

@Composable
fun ReaderScreen(
    container: AppContainer,
    book: Int,
    chapter: Int,
    verse: Int,
    /** Opened from a link to [verse], which is then marked for a moment. */
    visit: Boolean,
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    onSettings: () -> Unit,
    onBibles: () -> Unit,
    onIntro: (book: Int) -> Unit,
    onOpenVerse: (verseId: Int) -> Unit,
    onPerson: (id: Int) -> Unit = {},
    onShown: (Shown) -> Unit = {},
) {
    // The chapter on the page (book × 1000 + chapter; 0 before the first), which outlives a
    // visit to another screen, so coming back finds the reader's place and not the top.
    var shown by rememberSaveable { mutableIntStateOf(0) }
    val vm = viewModel {
        // Android may have closed the app meanwhile: reopen the chapter the reader had turned to.
        val at = if (shown == 0) Position(book, chapter) else Position(shown / 1000, shown % 1000)
        ReaderViewModel(
            container.repository, container.settings, at.book, at.chapter, verse,
            visit = visit && at == Position(book, chapter), container.downloads.changes,
        )
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val settings by container.settings.state.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val packs by vm.packs.collectAsStateWithLifecycle()
    val verseTexts by vm.verseTexts.collectAsStateWithLifecycle()
    val meaningLang by vm.meaningLang.collectAsStateWithLifecycle()
    val marks by container.user.marks.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val linkMark = remember { Animatable(0f) }
    var showLanguages by rememberSaveable { mutableStateOf(false) }
    var showChapters by rememberSaveable { mutableStateOf(false) }
    // The verse whose actions sheet (bookmark, highlight, note, copy, share, cross-references)
    // is open, and whether it opens on the cross-references.
    var actionsFor by rememberSaveable { mutableStateOf<Int?>(null) }
    var actionsOnRefs by rememberSaveable { mutableStateOf(false) }
    val speak = rememberSpeaker(container.pronouncer, settings.speechRate)
    val lang = uiLanguage()
    val books by produceState(emptyList<Book>(), lang) { value = container.repository.books(lang) }
    LaunchedEffect(lang) { vm.setLanguage(lang) }

    // Jump to the requested verse once, and to the top of each chapter turned to. Coming back
    // from another screen changes neither, so the page stays where it was.
    LaunchedEffect(state.position, state.loading) {
        if (state.loading) return@LaunchedEffect
        val here = state.position.book * 1000 + state.position.chapter
        if (shown != here) {
            val index = if (shown == 0 && vm.initialVerse > 0) state.verses.indexOfFirst { it.number == vm.initialVerse } else -1
            // +1 for the chapter header.
            listState.scrollToItem(index + 1)
            if (index >= 0 && visit) scope.launch {
                linkMark.snapTo(1f)
                delay(1_200)
                linkMark.animateTo(0f, tween(900))
            }
            shown = here
        }
        // Remember the verse at the top of the page, once it has been there a moment.
        snapshotFlow { listState.firstVisibleItemIndex }.collectLatest { first ->
            delay(400)
            state.verses.getOrNull((first - 1).coerceIn(0, (state.verses.size - 1).coerceAtLeast(0)))
                ?.let { vm.readingAt(state.position, it.number.coerceAtLeast(1)) }
        }
    }

    val bar = rememberBarScroll()
    PageScaffold(
        Modifier.barScroll(bar),
        widest = OPEN_BOOK,
        topBar = {
            CodexTopBar(
                // The chapter number stays whole when a long book name is cut short.
                title = state.bookName,
                titleEnd = state.position.chapter.toString().takeIf { state.bookName.isNotEmpty() },
                scroll = bar,
                onBack = onBack,
                // The title opens the chapters of this book, and from there its introduction.
                onTitleClick = { showChapters = true },
                titleClickLabel = stringResource(R.string.choose_chapter),
                actions = {
                    IconButton(onClick = vm::previous) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.previous_chapter))
                    }
                    IconButton(onClick = vm::next) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.next_chapter))
                    }
                    IconButton(onClick = { onSearch("") }) { Icon(Icons.Default.Search, contentDescription = stringResource(R.string.action_search)) }
                    // Languages are changed while reading; the rest of the settings are one tap further.
                    IconButton(onClick = { showLanguages = true }) {
                        Icon(painterResource(R.drawable.ic_translate), contentDescription = stringResource(R.string.reading_languages))
                    }
                },
            )
        },
    ) { padding ->
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            val swipe = with(LocalDensity.current) { 96.dp.toPx() }
            LazyColumn(
                state = listState,
                contentPadding = padding,
                // A sideways swipe turns the page: left for the next chapter, right for the previous.
                modifier = Modifier.pointerInput(state.position) {
                    var dx = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dx = 0f },
                        onDragEnd = {
                            if (dx < -swipe) vm.next() else if (dx > swipe) vm.previous()
                        },
                    ) { _, amount -> dx += amount }
                },
            ) {
                item(key = "header") {
                    fun name(key: String) = verseTexts.firstOrNull { it.key == key }?.translation
                    val (chosen, shown) = name(settings.verseText) to name(state.textKey)
                    val other = chosen != null && shown != null && state.textKey != settings.verseText && settings.showVerseText
                    ChapterHeader(
                        state.position.book, state.bookName, state.position.chapter,
                        note = if (other) stringResource(R.string.bible_without_book, chosen!!, shown!!) else null,
                    ) { onIntro(state.position.book) }
                }
                items(state.verses, key = { it.id }) { v ->
                    VerseItem(
                        v, settings, marks[v.id], state.crossRefs[v.id] ?: 0,
                        onWordClick = vm::select,
                        onSpeak = speak,
                        onActions = { actionsOnRefs = false; actionsFor = v.id },
                        onCrossRefs = { actionsOnRefs = true; actionsFor = v.id },
                        linkMark = if (v.number == verse && state.position == Position(book, chapter)) linkMark::value else null,
                    )
                }
                item(key = "footer") {
                    ChapterFooter(container, state, books, onPrevious = vm::previous, onNext = vm::next)
                }
            }
        }
    }

    if (showChapters) {
        books.getOrNull(state.position.book - 1)?.let { b ->
            ChapterSheet(
                container = container,
                book = b,
                current = state.position.chapter,
                onOpen = { c ->
                    showChapters = false
                    vm.open(b.id, c)
                },
                onIntro = {
                    showChapters = false
                    onIntro(b.id)
                },
                onDismiss = { showChapters = false },
            )
        }
    }

    actionsFor?.let { verseId ->
        val crossRefs by produceState<List<CrossRef>?>(null, verseId, settings.verseText, lang) {
            value = container.repository.crossReferences(verseId, settings.verseText, lang)
        }
        val shownOfVerse by produceState(emptyList<Shown>(), verseId, lang) { value = container.objects.ofVerse(verseId, lang) }
        val v = state.verses.firstOrNull { it.id == verseId }
        val reference = "${state.title}:${Ref.verse(verseId)}"
        val translation = verseTexts.firstOrNull { it.key == state.textKey }?.translation ?: BSB_NAME
        val shareText = buildString {
            append(v?.text ?: v?.words?.joinToString(" ") { Display.original(it, false) }.orEmpty())
            append("\n— ").append(reference).append(" (").append(translation).append(")")
        }
        VerseActionsSheet(
            reference = reference,
            mark = marks[verseId],
            crossRefs = crossRefs,
            startOnCrossRefs = actionsOnRefs,
            shareText = shareText,
            onToggleBookmark = { container.user.toggleBookmark(verseId) },
            onHighlight = { container.user.setHighlight(verseId, it) },
            onSaveNote = { container.user.setNote(verseId, it) },
            onOpenRef = { target ->
                actionsFor = null
                onOpenVerse(target)
            },
            onDismiss = { actionsFor = null },
            shown = shownOfVerse,
            onShown = {
                actionsFor = null
                onShown(it)
            },
        )
    }

    if (showLanguages) {
        LanguagesSheet(
            settings = settings,
            packs = packs,
            verseTexts = verseTexts,
            meaningLang = meaningLang,
            onUpdate = container.settings::update,
            onMeaningLang = vm::setMeaningLanguage,
            lastTextIn = container.settings::lastTextIn,
            onAllSettings = {
                showLanguages = false
                onSettings()
            },
            onMoreBibles = {
                showLanguages = false
                onBibles()
            },
            onDismiss = { showLanguages = false },
        )
    }

    selected?.let { details ->
        val lang = uiLanguage()
        // A name links to the person's page in Adam and Eve's family.
        val person by produceState<Pair<Int, String>?>(null, details.word.id, lang) {
            value = details.word.strongs?.let { s -> container.family.personFor(details.word.id, s, lang) }?.let { it.id to it.name }
        }
        WordSheet(
            details = details,
            settings = settings,
            meaningLang = meaningLang,
            meaningLanguages = listOf("en") + packs.filter { it.hasMeanings }.map { it.lang },
            onMeaningLang = vm::setMeaningLanguage,
            onSpeak = speak,
            onDismiss = vm::dismissWord,
            onFindAll = { strongs ->
                vm.dismissWord()
                onSearch(strongs)
            },
            person = person,
            onPerson = { id ->
                vm.dismissWord()
                onPerson(id)
            },
        )
    }
}


/** The chapter's title page: book name in its testament's colour, a large chapter numeral, and the way to the book's introduction. */
@Composable
private fun ChapterHeader(book: Int, bookName: String, chapter: Int, /** Why the verses are not from the chosen Bible. */ note: String?, onIntro: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Codex.space.l, vertical = Codex.space.s)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Eyebrow(stringResource(BookSection.of(book).label), color = bookAccent(book))
                Text(bookName, Modifier.padding(top = Codex.space.xs), style = MaterialTheme.typography.headlineSmall)
                LinkText(stringResource(R.string.intro_about_book), onIntro)
            }
            Text(
                "$chapter",
                style = MaterialTheme.typography.displayMedium,
                color = Codex.colors.rubric,
            )
        }
        note?.let {
            Text(it, Modifier.padding(top = Codex.space.xs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Rule(Modifier.padding(top = Codex.space.s))
    }
}

/**
 * The end of the chapter: its day in the reading plan, if that has come, and the way on
 * to the chapters either side.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChapterFooter(container: AppContainer, state: ReaderState, books: List<Book>, onPrevious: () -> Unit, onNext: () -> Unit) {
    val planState by container.user.plan.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth().padding(Codex.space.l), verticalArrangement = Arrangement.spacedBy(Codex.space.m)) {
        val plan = ReadingPlan.byId(planState.planId)
        val today = planState.today(rememberToday())
        // Today's reading, or an earlier day's for a reader who is catching up.
        val day = plan?.schedule?.indexOfFirst { state.position in it }?.plus(1)?.takeIf { it > 0 }
        if (plan != null && day != null && today != null && day <= today) {
            val done = day in planState.done
            LeafCard(accent = Codex.colors.gold) {
                Eyebrow(stringResource(if (day == today) R.string.plan_today else R.string.plan_day, day), color = MaterialTheme.colorScheme.secondary)
                Text(readingLabel(plan.schedule[day - 1], books), Modifier.padding(top = Codex.space.xs), style = MaterialTheme.typography.titleMedium)
                Pill(
                    stringResource(if (done) R.string.plan_mark_unread else R.string.plan_mark_read),
                    { container.user.setDayDone(day, !done) },
                    Modifier.padding(top = Codex.space.s),
                    icon = painterResource(R.drawable.ic_checklist),
                    emphasized = !done,
                )
            }
        }
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            state.previous?.let { (_, name) ->
                Pill("‹  $name", onPrevious)
            } ?: Spacer(Modifier.size(1.dp))
            state.next?.let { (_, name) ->
                Pill("$name  ›", onNext, emphasized = true)
            }
        }
        Text(
            stringResource(R.string.swipe_hint),
            Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerseItem(
    verse: Verse,
    settings: Settings,
    mark: Mark?,
    crossRefs: Int,
    onWordClick: (Word) -> Unit,
    onSpeak: (text: String, lang: Char) -> Unit,
    onActions: () -> Unit,
    onCrossRefs: () -> Unit,
    /** How strongly to mark the verse a link led to (1 to 0), or null. */
    linkMark: (() -> Float)? = null,
) {
    val scale = settings.textScale
    val space = settings.spacing.factor
    val verseLabel = if (verse.number == 0) stringResource(R.string.psalm_title_description)
    else stringResource(R.string.verse_description, verse.number)
    val actionsLabel = stringResource(R.string.verse_actions)
    val background = mark?.highlight?.color() ?: Color.Transparent
    val gold = Codex.colors.gold
    Column(
        Modifier
            .fillMaxWidth()
            .background(background)
            .then(if (linkMark == null) Modifier else Modifier.drawBehind { drawRect(gold, alpha = 0.18f * linkMark()) })
            // Holding a verse also opens its actions.
            .pointerInput(verse.id) { detectTapGestures(onLongPress = { onActions() }) }
            .padding(horizontal = 16.dp, vertical = 12.dp * space),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Tapping the verse number opens bookmark, highlight, note and cross-references.
            Row(
                Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp) // a full-size tap target
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClickLabel = actionsLabel, onClick = onActions)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (verse.number == 0) stringResource(R.string.psalm_title) else verse.number.toString(),
                    // Screen readers can jump verse to verse via headings.
                    Modifier.semantics {
                        heading()
                        contentDescription = verseLabel
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 15.sp * scale,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    color = Codex.colors.rubric,
                )
                if (mark?.bookmarked == true) {
                    Icon(
                        painterResource(R.drawable.ic_bookmark),
                        contentDescription = stringResource(R.string.bookmarked),
                        modifier = Modifier.padding(start = 4.dp).size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                if (!mark?.note.isNullOrEmpty()) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = stringResource(R.string.has_note),
                        modifier = Modifier.padding(start = 4.dp).size(16.dp),
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            verse.altRef?.let {
                Text("  $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            }
            if (crossRefs > 0) {
                // Related verses elsewhere: a small link mark that opens them directly.
                val label = pluralStringResource(R.plurals.cross_reference_count, crossRefs, crossRefs)
                Row(
                    Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(Codex.pill)
                        .clickable(onClickLabel = label, onClick = onCrossRefs)
                        .semantics(mergeDescendants = true) { contentDescription = label }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(R.drawable.ic_link), contentDescription = null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("$crossRefs", Modifier.padding(start = 2.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.weight(1f))
            if (verse.words.isNotEmpty()) {
                val lang = verse.words.first().lang
                IconButton(
                    onClick = { onSpeak(verse.words.joinToString(" ") { Display.speakable(it.text, it.lang) }, lang) },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_volume_up),
                        contentDescription = stringResource(R.string.listen_verse, languageName(lang)),
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        mark?.note?.takeIf { it.isNotEmpty() }?.let { note ->
            Text(
                note,
                Modifier
                    .padding(top = 4.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClickLabel = actionsLabel, onClick = onActions)
                    .background(MaterialTheme.colorScheme.tertiaryContainer)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 14.sp * scale,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
        if (settings.showVerseText && verse.text != null) {
            Text(
                verse.text,
                // The verse itself opens its actions too: that is where most readers try first.
                Modifier
                    .clip(MaterialTheme.shapes.small)
                    .combinedClickable(onClickLabel = actionsLabel, onLongClick = onActions, onClick = onActions)
                    .padding(top = 4.dp, bottom = 8.dp * space),
                style = MaterialTheme.typography.bodyLarge.verse(),
                fontSize = 16.sp * scale,
                lineHeight = 24.sp * scale * (1f + (space - 1f) / 3f),
            )
        }
        if (verse.words.isNotEmpty()) {
            // Hebrew reads right to left, so its words flow from the right edge.
            val direction = if (verse.words.first().isHebrew) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp * space),
                    verticalArrangement = Arrangement.spacedBy(6.dp * space),
                ) {
                    for (word in verse.words) {
                        key(word.id) {
                            // RTL only orders the cards; inside a card the English and
                            // transliteration must stay LTR or their punctuation mirrors.
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                WordCard(word, settings, onClick = { onWordClick(word) })
                            }
                        }
                    }
                }
            }
        }
    }
    Rule()
}
