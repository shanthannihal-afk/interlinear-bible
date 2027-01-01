package org.openinterlinear.bible.ui.bibles

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.AppLanguage
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.BibleDownloads
import org.openinterlinear.bible.data.BibleDownloads.Problem
import org.openinterlinear.bible.data.BibleDownloads.State
import org.openinterlinear.bible.data.VerseTextInfo
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.GoldProgress
import org.openinterlinear.bible.ui.theme.InkCard
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.page
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.SectionTitle
import org.openinterlinear.bible.ui.uiLanguage

/**
 * Settings → Bibles: every Bible the app can show. Those in the APK are always there;
 * the others are downloaded on request (about 1 MB each) or added from a file someone
 * shared. Tapping a Bible on the phone reads with it.
 */
@Composable
fun BiblesScreen(container: AppContainer, onBack: () -> Unit) {
    val downloads = container.downloads
    val states by downloads.states.collectAsStateWithLifecycle()
    val changes by downloads.changes.collectAsStateWithLifecycle()
    val failure by downloads.failures.collectAsStateWithLifecycle()
    val settings by container.settings.state.collectAsStateWithLifecycle()
    val onPhone by produceState(emptyList<VerseTextInfo>(), changes) { value = container.repository.verseTextOptions() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    fun problemText(problem: Problem) = context.getString(
        when (problem) {
            Problem.NETWORK -> R.string.bibles_error_network
            Problem.DAMAGED -> R.string.bibles_error_damaged
            Problem.NOT_A_BIBLE -> R.string.bibles_error_file
        },
    )

    /** The languages whose Bibles are shown. At first none, so that the page is a list of languages; the one being read stands out. */
    val open = rememberSaveable(saver = listSaver({ it.toList() }, { it.toMutableStateList() })) { mutableStateListOf<String>() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val message = try {
                    val added = downloads.import(uri)
                    if (added.lang !in open) open.add(added.lang)
                    context.getString(R.string.bibles_added, added.translation)
                } catch (e: BibleDownloads.Failure) {
                    problemText(e.problem)
                } catch (e: Exception) {
                    problemText(Problem.NOT_A_BIBLE)
                }
                snackbar.showSnackbar(message)
            }
        }
    }
    LaunchedEffect(failure) {
        failure?.let { (_, problem) ->
            downloads.clearFailure() // which starts this effect anew; so the message lives in its own scope
            scope.launch { snackbar.showSnackbar(problemText(problem)) }
        }
    }

    val read = { key: String -> container.settings.update { it.copy(verseText = key, showVerseText = true) } }
    val catalogKeys = remember { downloads.catalog.map { it.key }.toSet() }
    val ui = uiLanguage()

    val bar = rememberBarScroll()
    PageScaffold(
        Modifier.barScroll(bar),
        topBar = { BackTopBar(stringResource(R.string.bibles_title), onBack, bar) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            contentPadding = padding.page(top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(stringResource(R.string.bibles_intro), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.bibles_more_soon), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium)
                Pill(
                    stringResource(R.string.bibles_add_file),
                    onClick = { picker.launch(arrayOf("*/*")) },
                    modifier = Modifier.padding(top = 12.dp),
                    icon = rememberVectorPainter(Icons.Default.Add),
                )
                // Everything not yet on the phone, in one go, while nothing else is downloading.
                val missing = downloads.catalog.filter { states[it.key] == State.Available }
                if (missing.isNotEmpty() && states.values.none { it is State.Downloading }) {
                    val describe = stringResource(R.string.bibles_download_all_desc)
                    Pill(
                        stringResource(R.string.bibles_download_all, missing.sumOf { it.size } / 1_048_576.0),
                        onClick = { downloads.downloadAll() },
                        modifier = Modifier.padding(top = 8.dp).semantics { contentDescription = describe },
                    )
                }
            }
            fun LazyListScope.language(lang: String) {
                val builtIn = onPhone.filter { it.lang == lang && it.key !in catalogKeys }
                val more = downloads.catalog.filter { it.lang == lang }
                val name = AppLanguage.nativeName(lang)
                val title = listOf(name, AppLanguage.nameIn(lang, ui)).distinct().joinToString(" · ")
                // A language with one Bible is that Bible; the others open on a tap.
                val single = builtIn.size + more.size == 1
                if (!single) item(key = "lang-$lang") {
                    LanguageRow(
                        title, (builtIn.map { it.short } + more.map { it.short }).joinToString(", "), open = lang in open,
                        reading = settings.showVerseText && settings.verseLang == lang,
                    ) { if (!open.remove(lang)) open.add(lang) }
                }
                if (!single && lang !in open) return
                val place = if (single) Modifier else Modifier.padding(start = Codex.space.m)
                items(builtIn, key = { it.key }) { t ->
                    val reading = settings.showVerseText && settings.verseText == t.key
                    BibleRow(
                        title = t.translation,
                        detail = details(t.short, t.license, null, stringResource(R.string.bibles_built_in), reading),
                        reading = reading,
                        onRead = { read(t.key) },
                        modifier = place,
                        language = title.takeIf { single },
                    )
                }
                items(more, key = { it.key }) { e ->
                    val state = states[e.key] ?: State.Available
                    val reading = settings.showVerseText && settings.verseText == e.key && state == State.Downloaded
                    val size = stringResource(R.string.bibles_size_mb, e.size / 1_000_000f)
                    val testament = when (e.testament) {
                        "ot" -> stringResource(R.string.bibles_ot_only)
                        "nt" -> stringResource(R.string.bibles_nt_only)
                        "nt+" -> stringResource(R.string.bibles_nt_and_ot, e.otBooks)
                        else -> null
                    }
                    val status = if (state == State.Downloaded) stringResource(R.string.bibles_downloaded) else size
                    // "NT" alone says nothing when it is heard: there the language stands for the Bible.
                    val short = e.short.takeIf { it != "NT" }
                    val called = short ?: name
                    BibleRow(
                        title = e.translation,
                        detail = details(short, e.license, testament, status, reading),
                        reading = reading,
                        progress = (state as? State.Downloading)?.progress,
                        onRead = if (state == State.Downloaded) ({ read(e.key) }) else null,
                        modifier = place,
                        language = title.takeIf { single },
                    ) {
                        when (state) {
                            State.Available -> {
                                val label = stringResource(R.string.bibles_download)
                                val description = stringResource(R.string.bibles_download_desc, called, size)
                                TextButton(
                                    onClick = { downloads.download(e.key) },
                                    modifier = Modifier.semantics { contentDescription = description },
                                ) { Text(label) }
                            }
                            is State.Downloading -> TextButton(onClick = { downloads.cancel(e.key) }) {
                                Text(stringResource(R.string.bibles_stop))
                            }
                            State.Downloaded -> DownloadedMenu(
                                short = called,
                                onShare = {
                                    downloads.shareIntent(e.key, context.getString(R.string.bibles_share_text, e.translation))
                                        ?.let { context.startActivity(it) }
                                },
                                onRemove = {
                                    if (!e.isLanguage) container.settings.update { it.withoutBible(e.key, onPhone, ui) }
                                    downloads.remove(e.key)
                                },
                            )
                        }
                    }
                }
            }
            // First the app's languages, the reader's own at the top; then the others, whole Bibles before parts.
            for (lang in AppLanguage.supported.sortedByDescending { it == ui }) language(lang)
            val others = downloads.catalog.filter { it.lang !in AppLanguage.supported }.groupBy { it.lang }
            val (whole, parts) = others.keys.partition { lang -> others.getValue(lang).any { it.testament == "all" } }
            if (whole.isNotEmpty()) item(key = "more") { SectionTitle(stringResource(R.string.bibles_more_languages), Modifier.padding(top = 20.dp, bottom = 4.dp)) }
            for (lang in whole) language(lang)
            if (parts.isNotEmpty()) item(key = "parts") { SectionTitle(stringResource(R.string.testament_new), Modifier.padding(top = 20.dp, bottom = 4.dp)) }
            for (lang in parts) language(lang)
            item {
                Text(
                    stringResource(R.string.bibles_source_note),
                    Modifier.padding(top = 16.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun details(short: String?, license: String, testament: String?, status: String, reading: Boolean): String =
    listOfNotNull(short, license, testament, if (reading) stringResource(R.string.bibles_reading) else status)
        .filter { it.isNotBlank() }
        .joinToString(" · ")

/** A language with several Bibles, by their short names; a tap shows or hides them. */
@Composable
private fun LanguageRow(title: String, bibles: String, open: Boolean, reading: Boolean, onToggle: () -> Unit) {
    InkCard(
        Modifier.semantics(mergeDescendants = true) {
            heading()
            if (open) collapse { onToggle(); true } else expand { onToggle(); true }
        },
        onClick = onToggle, selected = reading && !open,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (!open) Text(
                    bibles, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(if (open) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

/** One Bible: its full name, short name, licence and state, with an action on the right; above them its [language] where it is the only one. */
@Composable
private fun BibleRow(
    title: String,
    detail: String,
    reading: Boolean,
    onRead: (() -> Unit)?,
    modifier: Modifier = Modifier,
    language: String? = null,
    progress: Float? = null,
    action: @Composable () -> Unit = {},
) {
    InkCard(modifier, onClick = onRead, selected = reading) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                language?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                Text(title, style = if (language == null) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium)
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                progress?.let { GoldProgress(it, Modifier.padding(top = 8.dp)) }
            }
            action()
        }
    }
}

@Composable
private fun DownloadedMenu(short: String, onShare: () -> Unit, onRemove: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.bibles_more_actions, short))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.bibles_share_file)) },
                onClick = {
                    open = false
                    onShare()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.bibles_remove)) },
                onClick = {
                    open = false
                    onRemove()
                },
            )
        }
    }
}
