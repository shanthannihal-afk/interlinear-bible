package org.openinterlinear.bible.ui.bibles

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.GoldProgress
import org.openinterlinear.bible.ui.theme.InkCard
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.SectionTitle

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

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val message = try {
                    context.getString(R.string.bibles_added, downloads.import(uri).translation)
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
            downloads.clearFailure()
            snackbar.showSnackbar(problemText(problem))
        }
    }

    val read = { key: String -> container.settings.update { it.copy(verseText = key, showVerseText = true) } }
    val catalogKeys = remember { downloads.catalog.map { it.key }.toSet() }

    val bar = rememberBarScroll()
    Scaffold(
        Modifier.barScroll(bar),
        topBar = { BackTopBar(stringResource(R.string.bibles_title), onBack, bar) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(stringResource(R.string.bibles_intro), style = MaterialTheme.typography.bodyMedium)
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
            for (lang in AppLanguage.supported) {
                val builtIn = onPhone.filter { it.lang == lang && it.key !in catalogKeys }
                val more = downloads.catalog.filter { it.lang == lang }
                if (builtIn.isEmpty() && more.isEmpty()) continue
                item(key = "lang-$lang") {
                    SectionTitle(
                        if (lang == "en") stringResource(R.string.english) else AppLanguage.nativeName(lang),
                        Modifier.padding(top = 20.dp, bottom = 4.dp),
                    )
                }
                items(builtIn, key = { it.key }) { t ->
                    val reading = settings.showVerseText && settings.verseText == t.key
                    BibleRow(
                        title = t.translation,
                        detail = details(t.short, t.license, null, stringResource(R.string.bibles_built_in), reading),
                        reading = reading,
                        onRead = { read(t.key) },
                    )
                }
                items(more, key = { it.key }) { e ->
                    val state = states[e.key] ?: State.Available
                    val reading = settings.showVerseText && settings.verseText == e.key && state == State.Downloaded
                    val size = stringResource(R.string.bibles_size_mb, e.size / 1_000_000f)
                    val testament = when (e.testament) {
                        "ot" -> stringResource(R.string.bibles_ot_only)
                        "nt" -> stringResource(R.string.bibles_nt_only)
                        else -> null
                    }
                    val status = if (state == State.Downloaded) stringResource(R.string.bibles_downloaded) else size
                    BibleRow(
                        title = e.translation,
                        detail = details(e.short, e.license, testament, status, reading),
                        reading = reading,
                        progress = (state as? State.Downloading)?.progress,
                        onRead = if (state == State.Downloaded) ({ read(e.key) }) else null,
                    ) {
                        when (state) {
                            State.Available -> {
                                val label = stringResource(R.string.bibles_download)
                                val description = stringResource(R.string.bibles_download_desc, e.short, size)
                                TextButton(
                                    onClick = { downloads.download(e.key) },
                                    modifier = Modifier.semantics { contentDescription = description },
                                ) { Text(label) }
                            }
                            is State.Downloading -> TextButton(onClick = { downloads.cancel(e.key) }) {
                                Text(stringResource(R.string.bibles_stop))
                            }
                            State.Downloaded -> DownloadedMenu(
                                short = e.short,
                                onShare = {
                                    downloads.shareIntent(e.key, context.getString(R.string.bibles_share_text, e.translation))
                                        ?.let { context.startActivity(it) }
                                },
                                onRemove = {
                                    // Reading with it? Go back to the language's first Bible.
                                    container.settings.update {
                                        if (it.verseText == e.key) it.copy(verseText = e.lang) else it
                                    }
                                    downloads.remove(e.key)
                                },
                            )
                        }
                    }
                }
            }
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
private fun details(short: String, license: String, testament: String?, status: String, reading: Boolean): String =
    listOfNotNull(short, license, testament, if (reading) stringResource(R.string.bibles_reading) else status)
        .filter { it.isNotBlank() }
        .joinToString(" · ")

/** One Bible: its full name, short name, licence and state, with an action on the right. */
@Composable
private fun BibleRow(
    title: String,
    detail: String,
    reading: Boolean,
    onRead: (() -> Unit)?,
    progress: Float? = null,
    action: @Composable () -> Unit = {},
) {
    InkCard(onClick = onRead, selected = reading) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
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
