package org.openinterlinear.bible.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.data.SearchHit
import org.openinterlinear.bible.R
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.uiLanguage

private data class ResultRow(val hit: SearchHit, val reference: String)

@Composable
fun SearchScreen(
    container: AppContainer,
    initialQuery: String,
    onBack: (() -> Unit)?,
    onOpen: (verseId: Int) -> Unit,
) {
    val settings by container.settings.state.collectAsStateWithLifecycle()
    val lang = uiLanguage()
    var input by rememberSaveable { mutableStateOf(initialQuery) }
    var submitted by rememberSaveable { mutableStateOf(initialQuery) }
    var results by remember { mutableStateOf<List<ResultRow>?>(null) }
    var searching by remember { mutableStateOf(false) }

    LaunchedEffect(submitted, settings.verseLang, settings.ntText, lang) {
        if (submitted.isBlank()) { results = null; return@LaunchedEffect }
        searching = true
        results = container.repository.search(submitted, settings).map {
            ResultRow(it, container.repository.reference(it.verseId, lang))
        }
        searching = false
    }

    Scaffold(topBar = { BackTopBar(stringResource(R.string.action_search), onBack) }) { padding ->
        Column(Modifier.padding(padding)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                singleLine = true,
                label = { Text(stringResource(R.string.search_hint)) },
                trailingIcon = {
                    IconButton(onClick = { submitted = input }) { Icon(Icons.Default.Search, contentDescription = stringResource(R.string.action_search)) }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submitted = input }),
            )
            if (searching) LinearProgressIndicator(Modifier.fillMaxWidth())
            results?.let { rows ->
                Text(
                    when {
                        rows.isEmpty() -> stringResource(R.string.search_none)
                        rows.size >= 500 -> stringResource(R.string.search_first_500)
                        else -> pluralStringResource(R.plurals.search_count, rows.size, rows.size)
                    },
                    Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
                LazyColumn {
                    items(rows, key = { it.hit.verseId }) { row ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onOpen(row.hit.verseId) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text(row.reference, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Text(row.hit.text, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
