package org.openinterlinear.bible.ui.reader

import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.CrossRef
import org.openinterlinear.bible.data.Highlight
import org.openinterlinear.bible.data.Mark
import org.openinterlinear.bible.data.Shown
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.verse

/** Highlight colour behind a verse; softer in the dark theme so text stays readable. */
@Composable
fun Highlight.color(): Color {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return when (this) {
        Highlight.YELLOW -> if (dark) Color(0x55FFD54F) else Color(0xFFFFF3B0)
        Highlight.GREEN -> if (dark) Color(0x5581C784) else Color(0xFFDCF0C8)
        Highlight.BLUE -> if (dark) Color(0x554FC3F7) else Color(0xFFD2EEFB)
        Highlight.PINK -> if (dark) Color(0x55F06292) else Color(0xFFFADAE6)
        Highlight.ORANGE -> if (dark) Color(0x55FFB74D) else Color(0xFFFFE3C2)
    }
}

@Composable
fun highlightName(h: Highlight): String = stringResource(
    when (h) {
        Highlight.YELLOW -> R.string.color_yellow
        Highlight.GREEN -> R.string.color_green
        Highlight.BLUE -> R.string.color_blue
        Highlight.PINK -> R.string.color_pink
        Highlight.ORANGE -> R.string.color_orange
    },
)

/**
 * What can be done with one verse: bookmark, highlight, write a note, and see related
 * verses. Opened by tapping the verse number.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VerseActionsSheet(
    reference: String,
    mark: Mark?,
    /** Null while loading. */
    crossRefs: List<CrossRef>?,
    /** Open on the cross-references rather than highlight and note. */
    startOnCrossRefs: Boolean = false,
    /** The verse as text with its reference, for copying and sharing. */
    shareText: String,
    onToggleBookmark: () -> Unit,
    onHighlight: (Highlight?) -> Unit,
    onSaveNote: (String) -> Unit,
    onOpenRef: (verseId: Int) -> Unit,
    onDismiss: () -> Unit,
    /** The objects in 3D, the finds and the evidence that belong to the verse. */
    shown: List<Shown> = emptyList(),
    onShown: (Shown) -> Unit = {},
) {
    var tab by rememberSaveable { mutableIntStateOf(if (startOnCrossRefs) 1 else 0) }
    // Kept here, not in the tab, and saved however the sheet is left: a note being written
    // must survive choosing a colour, looking at the cross-references or closing the sheet.
    var note by rememberSaveable(reference) { mutableStateOf(mark?.note.orEmpty()) }
    val keepNote = {
        val written = note.trim()
        if (written.isNotEmpty() && written != mark?.note.orEmpty()) onSaveNote(written)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { keepNote() }
    val context = LocalContext.current
    val copied = stringResource(R.string.verse_copied)
    val shareTitle = stringResource(R.string.share)
    ModalBottomSheet(
        onDismissRequest = {
            keepNote()
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            Text(reference, Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.headlineSmall, color = Codex.colors.rubric)
            // The quick actions: keep, copy, send.
            FlowRow(
                Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val bookmarked = mark?.bookmarked == true
                Pill(
                    stringResource(if (bookmarked) R.string.bookmarked else R.string.bookmark),
                    onToggleBookmark,
                    icon = painterResource(if (bookmarked) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border),
                    emphasized = bookmarked,
                )
                Pill(stringResource(R.string.copy), {
                    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(reference, shareText))
                    // Android 13 and later confirm a copy themselves.
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
                }, icon = painterResource(R.drawable.ic_copy))
                Pill(shareTitle, {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText)
                    context.startActivity(Intent.createChooser(send, shareTitle))
                }, icon = rememberVectorPainter(Icons.Default.Share))
            }
            if (shown.isNotEmpty()) {
                Eyebrow(stringResource(R.string.verse_shown), Modifier.padding(horizontal = 24.dp))
                FlowRow(
                    Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (s in shown) {
                        val icon = when (s.kind) {
                            Shown.Kind.Law -> R.drawable.ic_checklist
                            Shown.Kind.Object -> R.drawable.ic_model
                            Shown.Kind.Find -> R.drawable.ic_picture
                            Shown.Kind.Evidence -> R.drawable.ic_book
                            Shown.Kind.Record -> R.drawable.ic_globe
                        }
                        Pill(s.name, {
                            keepNote()
                            onShown(s)
                        }, icon = painterResource(icon))
                    }
                }
            }
            SecondaryTabRow(selectedTabIndex = tab, modifier = Modifier.padding(top = 8.dp), containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.highlight_and_note)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = {
                    Text(stringResource(R.string.cross_references) + (crossRefs?.size?.takeIf { it > 0 }?.let { " ($it)" } ?: ""))
                })
            }
            when (tab) {
                0 -> MarkTab(mark, note, { note = it }, onHighlight, onSaveNote)
                else -> CrossRefTab(crossRefs) { target ->
                    keepNote()
                    onOpenRef(target)
                }
            }
        }
    }
}

@Composable
private fun MarkTab(
    mark: Mark?,
    note: String,
    onNote: (String) -> Unit,
    onHighlight: (Highlight?) -> Unit,
    onSaveNote: (String) -> Unit,
) {
    Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        Text(stringResource(R.string.highlight), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            for (h in Highlight.entries) {
                val chosen = mark?.highlight == h
                val name = highlightName(h)
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(h.color())
                        .border(if (chosen) 3.dp else 1.dp, if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable(role = Role.RadioButton) { onHighlight(if (chosen) null else h) }
                        .semantics {
                            contentDescription = name
                            selected = chosen
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (chosen) Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            if (mark?.highlight != null) {
                TextButton(onClick = { onHighlight(null) }) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.remove_highlight), Modifier.padding(start = 4.dp))
                }
            }
        }

        Text(
            stringResource(R.string.my_note),
            Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        OutlinedTextField(
            value = note,
            onValueChange = onNote,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            placeholder = { Text(stringResource(R.string.note_hint)) },
            minLines = 3,
        )
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
            if (!mark?.note.isNullOrEmpty()) {
                TextButton(onClick = {
                    onNote("")
                    onSaveNote("")
                }) { Text(stringResource(R.string.delete_note)) }
                Spacer(Modifier.size(8.dp))
            }
            FilledTonalButton(onClick = { onSaveNote(note) }, enabled = note.trim() != mark?.note.orEmpty()) {
                Text(stringResource(R.string.save_note))
            }
        }
    }
}

@Composable
private fun CrossRefTab(crossRefs: List<CrossRef>?, onOpenRef: (Int) -> Unit) {
    when {
        crossRefs == null -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        crossRefs.isEmpty() -> Text(
            stringResource(R.string.no_cross_references),
            Modifier.padding(24.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else -> LazyColumn(Modifier.fillMaxWidth()) {
            item {
                Text(
                    stringResource(R.string.cross_references_source),
                    Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(crossRefs, key = { "${it.start}-${it.end}" }) { ref ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpenRef(ref.start) }
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                ) {
                    Text(ref.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    if (ref.text.isNotEmpty()) {
                        Text(ref.text, style = MaterialTheme.typography.bodyMedium.verse(), maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
                HorizontalDivider(Modifier.padding(horizontal = 24.dp))
            }
        }
    }
}
