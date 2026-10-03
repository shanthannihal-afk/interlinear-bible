package org.openinterlinear.bible.ui.reader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.openinterlinear.bible.AppLanguage
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.PackInfo
import org.openinterlinear.bible.data.Settings
import org.openinterlinear.bible.ui.ChoiceChips

/** Hides the verse text; stands in for a language among the verse choices. */
private const val VERSE_TEXT_OFF = "off"

/**
 * The reading languages, switchable without leaving the chapter: the full verse
 * text, the gloss under each word, and the meanings in the word sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagesSheet(
    settings: Settings,
    packs: List<PackInfo>,
    meaningLang: String,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onMeaningLang: (String) -> Unit,
    onAllSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(stringResource(R.string.reading_languages), style = MaterialTheme.typography.titleLarge)

            Group(stringResource(R.string.verse_translation))
            ChoiceChips(
                options = listOf("en" to stringResource(R.string.english_bsb)) +
                    packs.filter { it.hasVerses }.map { it.lang to AppLanguage.nativeName(it.lang) } +
                    (VERSE_TEXT_OFF to stringResource(R.string.hide_text)),
                selected = if (settings.showVerseText) settings.verseLang else VERSE_TEXT_OFF,
                onSelect = { lang ->
                    onUpdate { if (lang == VERSE_TEXT_OFF) it.copy(showVerseText = false) else it.copy(verseLang = lang, showVerseText = true) }
                },
            )

            Group(stringResource(R.string.word_by_word))
            val ntOnly = stringResource(R.string.new_testament_only)
            ChoiceChips(
                options = listOf("en" to stringResource(R.string.english)) +
                    packs.filter { it.hasGlosses }.map { it.lang to ntOnly.format(AppLanguage.nativeName(it.lang)) },
                selected = settings.glossLang,
                onSelect = { lang -> onUpdate { it.copy(glossLang = lang) } },
            )

            Group(stringResource(R.string.meanings_language))
            ChoiceChips(
                options = listOf("en" to stringResource(R.string.english)) +
                    packs.filter { it.hasMeanings }.map { it.lang to AppLanguage.nativeName(it.lang) },
                selected = meaningLang,
                onSelect = onMeaningLang,
            )
            Text(
                stringResource(R.string.english_only_note),
                Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            TextButton(onClick = onAllSettings, modifier = Modifier.padding(top = 16.dp)) {
                Text(stringResource(R.string.all_settings))
            }
        }
    }
}

@Composable
private fun Group(title: String) {
    Text(
        title,
        Modifier.padding(top = 20.dp, bottom = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}
