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
import org.openinterlinear.bible.data.BSB_NAME
import org.openinterlinear.bible.data.PackInfo
import org.openinterlinear.bible.data.Settings
import org.openinterlinear.bible.data.VerseTextInfo
import org.openinterlinear.bible.ui.theme.LinkText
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
    verseTexts: List<VerseTextInfo>,
    meaningLang: String,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onMeaningLang: (String) -> Unit,
    /** The Bible last read in a language, if any. */
    lastTextIn: (lang: String) -> String?,
    onAllSettings: () -> Unit,
    /** Opens Settings → Bibles, to download more. */
    onMoreBibles: () -> Unit,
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
            // First the language, then which Bible in it when there is more than one.
            val texts = verseTexts.ifEmpty {
                listOf(VerseTextInfo("en", "en", "BSB", BSB_NAME, "", "", "")) +
                    packs.filter { it.hasVerses }.map { VerseTextInfo(it.lang, it.lang, it.lang, it.translation, it.license, "", "") }
            }
            val english = stringResource(R.string.english)
            ChoiceChips(
                options = texts.map { it.lang }.distinct().map { it to if (it == "en") english else AppLanguage.nativeName(it) } +
                    (VERSE_TEXT_OFF to stringResource(R.string.hide_text)),
                selected = if (settings.showVerseText) settings.verseLang else VERSE_TEXT_OFF,
                onSelect = { lang ->
                    onUpdate {
                        when (lang) {
                            VERSE_TEXT_OFF -> it.copy(showVerseText = false)
                            it.verseLang -> it.copy(showVerseText = true)
                            else -> {
                                val there = texts.filter { t -> t.lang == lang }.map { t -> t.key }
                                it.copy(verseText = lastTextIn(lang)?.takeIf { key -> key in there } ?: there.first(), showVerseText = true)
                            }
                        }
                    }
                },
            )
            if (settings.showVerseText) {
                val inLanguage = texts.filter { it.lang == settings.verseLang }
                if (inLanguage.size > 1) {
                    Text(
                        stringResource(R.string.translation_label),
                        Modifier.padding(top = 12.dp, bottom = 4.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ChoiceChips(
                        options = inLanguage.map { it.key to it.short },
                        selected = settings.verseText,
                        onSelect = { key -> onUpdate { it.copy(verseText = key, showVerseText = true) } },
                    )
                }
                texts.firstOrNull { it.key == settings.verseText }?.let { t ->
                    Text(
                        listOf(t.translation, t.license).filter { it.isNotBlank() }.joinToString(" · "),
                        Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            LinkText(stringResource(R.string.more_bibles), onMoreBibles, Modifier.padding(top = 4.dp))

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
