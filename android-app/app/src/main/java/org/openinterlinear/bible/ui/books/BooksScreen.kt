package org.openinterlinear.bible.ui.books

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Book
import org.openinterlinear.bible.data.ReadingPlan
import org.openinterlinear.bible.data.readingLabel
import org.openinterlinear.bible.data.today
import org.openinterlinear.bible.ui.uiLanguage

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BooksScreen(
    container: AppContainer,
    onOpen: (book: Int, chapter: Int) -> Unit,
    onIntro: (book: Int) -> Unit,
    onAbout: () -> Unit,
    onSaved: () -> Unit,
    onPlans: () -> Unit,
) {
    val lang = uiLanguage()
    val books by produceState(emptyList<Book>(), lang) { value = container.repository.books(lang) }
    val last by container.settings.lastPosition.collectAsStateWithLifecycle()
    val planState by container.user.plan.collectAsStateWithLifecycle()
    var expanded by rememberSaveable { mutableIntStateOf(0) }
    val chaptersShown = stringResource(R.string.chapters_shown)
    val chaptersHidden = stringResource(R.string.chapters_hidden)
    val chapterDescription = stringResource(R.string.book_chapter_description)
    val continueReading = stringResource(R.string.continue_reading)
    val bookChapter = stringResource(R.string.book_chapter)
    val testaments = listOf("OT" to stringResource(R.string.old_testament), "NT" to stringResource(R.string.new_testament))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    // Search and settings are in the bottom bar.
                    IconButton(onClick = onPlans) {
                        Icon(painterResource(R.drawable.ic_checklist), contentDescription = stringResource(R.string.plans_title))
                    }
                    IconButton(onClick = onSaved) {
                        Icon(painterResource(R.drawable.ic_bookmarks), contentDescription = stringResource(R.string.saved_title))
                    }
                    IconButton(onClick = onAbout) { Icon(Icons.Default.Info, contentDescription = stringResource(R.string.action_about)) }
                },
            )
        },
    ) { padding ->
        // Render only once books are loaded: otherwise the "Continue reading" card
        // is inserted above the first visible item and ends up scrolled off-screen.
        if (books.isEmpty()) return@Scaffold
        LazyColumn(contentPadding = padding) {
            // Today's reading from the plan being followed, until the plan is finished.
            val plan = ReadingPlan.byId(planState.planId)
            val day = planState.today()
            if (plan != null && day != null && day <= plan.days && planState.done.size < plan.days) {
                item(key = "plan") {
                    val chapters = plan.schedule[day - 1]
                    val first = chapters.first()
                    Card(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp).clickable { onOpen(first.book, first.chapter) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.plan_today, day) + if (day in planState.done) " ✓" else "",
                                    Modifier.padding(start = 16.dp, top = 12.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                Text(readingLabel(chapters, books), Modifier.padding(start = 16.dp, bottom = 12.dp, end = 16.dp),
                                    style = MaterialTheme.typography.titleLarge)
                            }
                            TextButton(onClick = onPlans, Modifier.padding(end = 8.dp)) { Text(stringResource(R.string.plans_title)) }
                        }
                    }
                }
            }
            last?.let { pos ->
                val name = books.getOrNull(pos.book - 1)?.name
                if (name != null) {
                    item {
                        Card(
                            Modifier.fillMaxWidth().padding(16.dp).clickable { onOpen(pos.book, pos.chapter) },
                        ) {
                            Text(continueReading, Modifier.padding(start = 16.dp, top = 12.dp),
                                style = MaterialTheme.typography.labelMedium)
                            Text(bookChapter.format(name, pos.chapter), Modifier.padding(start = 16.dp, bottom = 12.dp, end = 16.dp),
                                style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
            for ((testament, label) in testaments) {
                item(key = testament) {
                    Text(label, Modifier.padding(start = 16.dp, top = 20.dp, bottom = 8.dp),
                        style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
                items(books.filter { it.testament == testament }, key = { it.id }) { book ->
                    Text(
                        book.name,
                        Modifier
                            .fillMaxWidth()
                            .clickable { expanded = if (expanded == book.id) 0 else book.id }
                            .semantics {
                                stateDescription = if (expanded == book.id) chaptersShown else chaptersHidden
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (expanded == book.id) FontWeight.Bold else null,
                    )
                    if (expanded == book.id) {
                        TextButton(onClick = { onIntro(book.id) }, Modifier.padding(start = 4.dp)) {
                            Text(stringResource(R.string.intro_about_book))
                        }
                        FlowRow(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (chapter in 1..book.chapters) {
                                OutlinedButton(
                                    onClick = { onOpen(book.id, chapter) },
                                    modifier = Modifier
                                        .size(56.dp)
                                        .semantics { contentDescription = chapterDescription.format(book.name, chapter) },
                                    contentPadding = PaddingValues(0.dp),
                                ) {
                                    Text("$chapter", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
