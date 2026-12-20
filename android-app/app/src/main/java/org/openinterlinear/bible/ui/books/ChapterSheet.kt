package org.openinterlinear.bible.ui.books

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Book
import org.openinterlinear.bible.data.BookIntro
import org.openinterlinear.bible.data.BookSection
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.LinkText
import org.openinterlinear.bible.ui.theme.bookAccent
import org.openinterlinear.bible.ui.uiLanguage
import org.openinterlinear.bible.ui.theme.SectionTitle

/**
 * A book's chapters to choose from, with its original title and a link to its
 * introduction. Opened from the Bible tab and from the reader's title.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChapterSheet(
    container: AppContainer,
    book: Book,
    /** The chapter being read, marked in the grid; 0 for none. */
    current: Int,
    onOpen: (chapter: Int) -> Unit,
    onIntro: () -> Unit,
    onDismiss: () -> Unit,
) {
    val lang = uiLanguage()
    val intro by produceState<BookIntro?>(null, book.id, lang) { value = container.repository.intro(book.id, lang) }
    val accent = bookAccent(book.id)
    val colors = MaterialTheme.colorScheme
    val chapterDescription = stringResource(R.string.book_chapter_description)

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surfaceContainerLow) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Codex.space.xl)
                .padding(bottom = Codex.space.xl),
        ) {
            Eyebrow(stringResource(BookSection.of(book.id).label), color = accent)
            Text(book.name, Modifier.padding(top = Codex.space.s), style = MaterialTheme.typography.headlineMedium)
            intro?.let { i ->
                Text(i.original, style = MaterialTheme.typography.titleLarge, color = accent)
                Text(
                    "${i.translit} · ${i.meaning}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = colors.onSurfaceVariant,
                )
            }
            LinkText(stringResource(R.string.intro_about_book), onIntro, Modifier.padding(top = Codex.space.s))

            SectionTitle(stringResource(R.string.chapters_label), Modifier.padding(top = Codex.space.l, bottom = Codex.space.m))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Codex.space.s), verticalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                for (chapter in 1..book.chapters) {
                    val here = chapter == current
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (here) colors.primary else colors.surfaceContainerLowest)
                            .border(1.dp, if (here) colors.primary else colors.outlineVariant, MaterialTheme.shapes.medium)
                            .clickable(role = Role.Button) { onOpen(chapter) }
                            .semantics {
                                contentDescription = chapterDescription.format(book.name, chapter)
                                selected = here
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "$chapter",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (here) colors.onPrimary else colors.onSurface,
                        )
                    }
                }
            }
        }
    }
}
