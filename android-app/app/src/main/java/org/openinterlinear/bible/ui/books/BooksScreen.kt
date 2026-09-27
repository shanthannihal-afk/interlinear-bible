package org.openinterlinear.bible.ui.books

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BooksScreen(
    container: AppContainer,
    onOpen: (book: Int, chapter: Int) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    val books by produceState(emptyList<Book>()) { value = container.repository.books() }
    val last by container.settings.lastPosition.collectAsStateWithLifecycle()
    var expanded by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = onSearch) { Icon(Icons.Default.Search, contentDescription = "Search") }
                    IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, contentDescription = "Settings") }
                    IconButton(onClick = onAbout) { Icon(Icons.Default.Info, contentDescription = "About") }
                },
            )
        },
    ) { padding ->
        // Render only once books are loaded: otherwise the "Continue reading" card
        // is inserted above the first visible item and ends up scrolled off-screen.
        if (books.isEmpty()) return@Scaffold
        LazyColumn(contentPadding = padding) {
            last?.let { pos ->
                val name = books.getOrNull(pos.book - 1)?.name
                if (name != null) {
                    item {
                        Card(
                            Modifier.fillMaxWidth().padding(16.dp).clickable { onOpen(pos.book, pos.chapter) },
                        ) {
                            Text("Continue reading", Modifier.padding(start = 16.dp, top = 12.dp),
                                style = MaterialTheme.typography.labelMedium)
                            Text("$name ${pos.chapter}", Modifier.padding(start = 16.dp, bottom = 12.dp, end = 16.dp),
                                style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
            for ((testament, label) in listOf("OT" to "Old Testament · Hebrew & Aramaic", "NT" to "New Testament · Greek")) {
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
                                stateDescription = if (expanded == book.id) "chapters shown" else "chapters hidden"
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (expanded == book.id) FontWeight.Bold else null,
                    )
                    if (expanded == book.id) {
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
                                        .semantics { contentDescription = "${book.name}, chapter $chapter" },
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
