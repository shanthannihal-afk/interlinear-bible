package org.openinterlinear.bible.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.CrossRef
import org.openinterlinear.bible.data.Mark
import org.openinterlinear.bible.data.Ref
import org.openinterlinear.bible.data.Settings
import org.openinterlinear.bible.data.Verse
import org.openinterlinear.bible.data.Word
import org.openinterlinear.bible.speech.rememberSpeaker
import org.openinterlinear.bible.text.Display
import org.openinterlinear.bible.ui.languageName
import org.openinterlinear.bible.ui.uiLanguage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    container: AppContainer,
    book: Int,
    chapter: Int,
    verse: Int,
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    onSettings: () -> Unit,
    onIntro: (book: Int) -> Unit,
    onOpenVerse: (verseId: Int) -> Unit,
) {
    val vm = viewModel { ReaderViewModel(container.repository, container.settings, book, chapter, verse) }
    val state by vm.state.collectAsStateWithLifecycle()
    val settings by container.settings.state.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val packs by vm.packs.collectAsStateWithLifecycle()
    val meaningLang by vm.meaningLang.collectAsStateWithLifecycle()
    val marks by container.user.marks.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var scrolledToInitialVerse by rememberSaveable { mutableStateOf(false) }
    var showLanguages by rememberSaveable { mutableStateOf(false) }
    // The verse whose actions sheet (bookmark, highlight, note, cross-references) is open.
    var actionsFor by rememberSaveable { mutableStateOf<Int?>(null) }
    val speak = rememberSpeaker(container.pronouncer, settings.speechRate)
    val lang = uiLanguage()
    LaunchedEffect(lang) { vm.setLanguage(lang) }

    // Jump to the requested verse once; after chapter changes, start at the top.
    LaunchedEffect(state.position, state.loading) {
        if (state.loading) return@LaunchedEffect
        if (!scrolledToInitialVerse) {
            scrolledToInitialVerse = true
            if (state.position == vm.initialPosition && vm.initialVerse > 0) {
                val index = state.verses.indexOfFirst { it.number == vm.initialVerse }
                if (index >= 0) listState.scrollToItem(index)
            }
        } else {
            listState.scrollToItem(0)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                // The book name opens the book's introduction.
                title = {
                    Text(
                        state.title,
                        Modifier.clickable(onClickLabel = stringResource(R.string.intro_about_book)) { onIntro(state.position.book) },
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back)) }
                },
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
            LazyColumn(state = listState, contentPadding = padding) {
                items(state.verses, key = { it.id }) { v ->
                    VerseItem(v, settings, marks[v.id], onWordClick = vm::select, onSpeak = speak, onActions = { actionsFor = v.id })
                }
            }
        }
    }

    actionsFor?.let { verseId ->
        val crossRefs by produceState<List<CrossRef>?>(null, verseId, settings.verseLang, lang) {
            value = container.repository.crossReferences(verseId, settings.verseLang, lang)
        }
        VerseActionsSheet(
            reference = "${state.title}:${Ref.verse(verseId)}",
            mark = marks[verseId],
            crossRefs = crossRefs,
            onToggleBookmark = { container.user.toggleBookmark(verseId) },
            onHighlight = { container.user.setHighlight(verseId, it) },
            onSaveNote = { container.user.setNote(verseId, it) },
            onOpenRef = { target ->
                actionsFor = null
                onOpenVerse(target)
            },
            onDismiss = { actionsFor = null },
        )
    }

    if (showLanguages) {
        LanguagesSheet(
            settings = settings,
            packs = packs,
            meaningLang = meaningLang,
            onUpdate = container.settings::update,
            onMeaningLang = vm::setMeaningLanguage,
            onAllSettings = {
                showLanguages = false
                onSettings()
            },
            onDismiss = { showLanguages = false },
        )
    }

    selected?.let { details ->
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
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerseItem(
    verse: Verse,
    settings: Settings,
    mark: Mark?,
    onWordClick: (Word) -> Unit,
    onSpeak: (text: String, lang: Char) -> Unit,
    onActions: () -> Unit,
) {
    val scale = settings.textScale
    val space = settings.spacing.factor
    val verseLabel = if (verse.number == 0) stringResource(R.string.psalm_title_description)
    else stringResource(R.string.verse_description, verse.number)
    val actionsLabel = stringResource(R.string.verse_actions)
    val background = mark?.highlight?.color() ?: Color.Transparent
    Column(Modifier.fillMaxWidth().background(background).padding(horizontal = 16.dp, vertical = 12.dp * space)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Tapping the verse number opens bookmark, highlight, note and cross-references.
            Row(
                Modifier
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
                    fontSize = 14.sp * scale,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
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
                Modifier.padding(top = 4.dp, bottom = 8.dp * space),
                style = MaterialTheme.typography.bodyLarge,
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
    HorizontalDivider()
}
