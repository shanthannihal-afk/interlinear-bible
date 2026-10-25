package org.openinterlinear.bible.ui.saved

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Book
import org.openinterlinear.bible.data.Mark
import org.openinterlinear.bible.data.Ref
import org.openinterlinear.bible.ui.ChoiceChips
import org.openinterlinear.bible.ui.reader.color
import org.openinterlinear.bible.ui.uiLanguage

private enum class Filter { ALL, BOOKMARKS, HIGHLIGHTS, NOTES }

/** Bookmarks, highlights and notes, newest first; tap one to open the verse. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(container: AppContainer, onBack: () -> Unit, onOpenVerse: (Int) -> Unit) {
    val lang = uiLanguage()
    val settings by container.settings.state.collectAsStateWithLifecycle()
    val marks by container.user.marks.collectAsStateWithLifecycle()
    val books by produceState(emptyList<Book>(), lang) { value = container.repository.books(lang) }
    var filter by rememberSaveable { mutableStateOf(Filter.ALL) }
    val shown = marks.values
        .filter {
            when (filter) {
                Filter.ALL -> true
                Filter.BOOKMARKS -> it.bookmarked
                Filter.HIGHLIGHTS -> it.highlight != null
                Filter.NOTES -> !it.note.isNullOrEmpty()
            }
        }
        .sortedByDescending { it.updated }
    val ids = shown.map { it.verseId }
    val texts by produceState(emptyMap<Int, String>(), ids, settings.verseLang) {
        value = container.repository.verses(ids, settings.verseLang).associate { it.verseId to it.text }
    }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val removed = stringResource(R.string.saved_removed)
    val undo = stringResource(R.string.undo)
    val shareTitle = stringResource(R.string.saved_title)

    fun reference(id: Int) = "${books.getOrNull(Ref.book(id) - 1)?.name ?: ""} ${Ref.chapter(id)}:${Ref.verse(id)}"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.saved_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    // There is no cloud backup; sharing the list as text is how notes leave the phone.
                    if (shown.isNotEmpty()) {
                        IconButton(onClick = {
                            val text = shown.joinToString("\n\n") { m ->
                                buildString {
                                    append(reference(m.verseId))
                                    texts[m.verseId]?.let { append("\n").append(it) }
                                    m.note?.let { append("\n— ").append(it) }
                                }
                            }
                            val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(Intent.EXTRA_SUBJECT, shareTitle)
                                .putExtra(Intent.EXTRA_TEXT, text)
                            context.startActivity(Intent.createChooser(send, shareTitle))
                        }) { Icon(Icons.Default.Share, contentDescription = stringResource(R.string.saved_share)) }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(contentPadding = padding, modifier = Modifier.fillMaxSize()) {
            item {
                Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    ChoiceChips(
                        listOf(
                            Filter.ALL to stringResource(R.string.saved_all),
                            Filter.BOOKMARKS to stringResource(R.string.saved_bookmarks),
                            Filter.HIGHLIGHTS to stringResource(R.string.saved_highlights),
                            Filter.NOTES to stringResource(R.string.saved_notes),
                        ),
                        filter,
                    ) { filter = it }
                }
            }
            if (shown.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.saved_empty),
                        Modifier.padding(24.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(shown, key = { it.verseId }) { m ->
                SavedRow(m, reference(m.verseId), texts[m.verseId], onClick = { onOpenVerse(m.verseId) }, onDelete = {
                    container.user.clear(m.verseId)
                    scope.launch {
                        if (snackbar.showSnackbar(removed, actionLabel = undo) == SnackbarResult.ActionPerformed) {
                            container.user.restore(m)
                        }
                    }
                })
                HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

@Composable
private fun SavedRow(mark: Mark, reference: String, text: String?, onClick: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                mark.highlight?.let { h -> Box(Modifier.size(12.dp).clip(CircleShape).background(h.color())) }
                Text(reference, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                if (mark.bookmarked) {
                    Icon(painterResource(R.drawable.ic_bookmark), contentDescription = stringResource(R.string.bookmarked),
                        modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                }
            }
            text?.let {
                Text(
                    it,
                    Modifier
                        .padding(top = 4.dp)
                        .then(mark.highlight?.let { h -> Modifier.background(h.color()) } ?: Modifier),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            mark.note?.let {
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.has_note),
                        modifier = Modifier.size(16.dp).padding(top = 2.dp), tint = MaterialTheme.colorScheme.tertiary)
                    Text(it, Modifier.padding(start = 6.dp), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary)
                }
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.saved_remove))
        }
    }
}
