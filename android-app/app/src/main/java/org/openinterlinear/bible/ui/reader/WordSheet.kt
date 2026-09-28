package org.openinterlinear.bible.ui.reader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.unit.dp
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Sense
import org.openinterlinear.bible.data.Settings
import org.openinterlinear.bible.data.WordDetails
import org.openinterlinear.bible.text.Display
import org.openinterlinear.bible.text.WordSource
import org.openinterlinear.bible.ui.theme.family

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordSheet(
    details: WordDetails,
    settings: Settings,
    onSpeak: (text: String, lang: Char) -> Unit,
    onDismiss: () -> Unit,
    onFindAll: (strongs: String) -> Unit,
) {
    val word = details.word
    val lex = details.lexicon
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Display.original(word, settings.showCantillation), style = type.displaySmall, fontFamily = settings.originalFont.family)
                SpeakButton(stringResource(R.string.pronounce_word)) { onSpeak(Display.speakable(word.text, word.lang), word.lang) }
            }
            word.translit?.let { Text(it, style = type.titleMedium, fontStyle = FontStyle.Italic, color = colors.onSurfaceVariant) }
            word.pron?.let { Text(stringResource(R.string.say_it, it), style = type.bodyMedium, color = colors.onSurfaceVariant) }
            Text("“${Display.gloss(word.gloss)}”", style = type.titleMedium, color = colors.primary)

            // Meanings may be translated; say how, and let the reader compare with the English.
            var english by remember(details) { mutableStateOf(false) }
            val translations = details.allSenses.mapNotNull { it.translation }
            val translationSource = when {
                translations.isEmpty() -> null
                translations.any { it.isMachine } -> "machine"
                else -> translations.first().source
            }
            translationSource?.let { TranslationBanner(it, english, onToggle = { english = !english }) }

            details.senses.firstOrNull()?.let { here ->
                Section(stringResource(R.string.meaning_here))
                SenseText(here.shown(english), here.occurrences, emphasis = true)
                details.senses.getOrNull(1)?.let { alt ->
                    Text(stringResource(R.string.also_possible), Modifier.padding(top = 8.dp), style = type.labelLarge)
                    SenseText(alt.shown(english), alt.occurrences, emphasis = false)
                }
                here.shown(english).comment?.let { note ->
                    Section(stringResource(R.string.note))
                    Text(note, style = type.bodyMedium)
                }
            }
            details.relatedNote?.let { related ->
                related.shown(english).comment?.let { note ->
                    Section(stringResource(R.string.note_from, related.lemma))
                    Text(note, style = type.bodyMedium)
                }
            }

            if (lex != null) {
                Section(stringResource(R.string.dictionary_form))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(lex.lemma, style = type.headlineSmall, fontFamily = settings.originalFont.family)
                    // Some lemmas list spelling variants ("Δαυείδ, Δαυίδ, Δαβίδ"); say the first.
                    SpeakButton(stringResource(R.string.pronounce_lemma)) {
                        onSpeak(Display.speakable(lex.lemma.substringBefore(','), word.lang), word.lang)
                    }
                }
                val line = listOfNotNull(lex.translit, lex.strongs, stringResource(R.string.times_in_bible, details.occurrences)).joinToString(" · ")
                Text(line, style = type.bodyMedium, color = colors.onSurfaceVariant)
                Text(lex.gloss, style = type.titleMedium, modifier = Modifier.padding(top = 4.dp))
                // Trusted study sites for this word, for readers who want to go deeper.
                val uriHandler = LocalUriHandler.current
                Text(stringResource(R.string.learn_more), Modifier.padding(top = 12.dp), style = type.labelLarge)
                FlowRow {
                    for ((name, url) in Display.studyLinks(lex.strongs)) {
                        TextButton(onClick = { runCatching { uriHandler.openUri(url) } }) { Text(name) }
                    }
                }
            }

            if (details.otherSenses.isNotEmpty()) {
                val lemma = details.senses.firstOrNull()?.lemma ?: details.otherSenses.first().lemma
                Section(stringResource(if (details.senses.isEmpty()) R.string.possible_meanings else R.string.other_meanings, lemma))
                var showAll by remember(details) { mutableStateOf(false) }
                val shown = if (showAll) details.otherSenses else details.otherSenses.take(3)
                for (s in shown) {
                    Column(Modifier.padding(vertical = 6.dp)) { SenseText(s.shown(english), s.occurrences, emphasis = false) }
                }
                if (details.otherSenses.size > 3) {
                    TextButton(onClick = { showAll = !showAll }) {
                        Text(if (showAll) stringResource(R.string.show_fewer) else stringResource(R.string.show_all_meanings, details.otherSenses.size))
                    }
                }
            }

            if (details.senses.isNotEmpty() || details.otherSenses.isNotEmpty()) {
                val dictionary = if (word.lang == 'G') "UBS Dictionary of New Testament Greek" else "UBS Dictionary of Biblical Hebrew"
                val translators = translations.filter { it.isMachine }.mapNotNull { it.translator }.distinct()
                val machineNote = if (translators.isNotEmpty() && !english) {
                    " · " + stringResource(R.string.machine_credit, translators.joinToString(", "))
                } else ""
                Text(
                    stringResource(R.string.meanings_credit, dictionary) + machineNote,
                    Modifier.padding(top = 8.dp),
                    style = type.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }

            if (details.parsing.isNotEmpty()) {
                Section(stringResource(R.string.grammar))
                for (p in details.parsing) {
                    Text(p.summary, style = type.bodyLarge)
                    p.meaning?.let { Text(it, style = type.bodySmall, color = colors.onSurfaceVariant) }
                }
            }

            val source = when (val s = Display.source(word)) {
                is WordSource.Editions -> stringResource(R.string.source_found_in, s.names)
                WordSource.Qere -> stringResource(R.string.source_qere)
                WordSource.Restored -> stringResource(R.string.source_restored)
                WordSource.Septuagint -> stringResource(R.string.source_lxx)
                null -> null
            }
            if (source != null || word.note != null) {
                Section(stringResource(R.string.manuscripts))
                source?.let { Text(it, style = type.bodyMedium) }
                word.note?.let { Text(stringResource(R.string.variant, it), style = type.bodySmall, color = colors.onSurfaceVariant) }
            }

            lex?.definition?.takeIf { it.isNotBlank() }?.let { html ->
                Section(stringResource(R.string.definition))
                Text(AnnotatedString.fromHtml(Display.lexiconHtml(html)), style = type.bodyMedium)
            }

            val strongs = word.strongs
            if (strongs != null && details.occurrences > 1) {
                Button(onClick = { onFindAll(strongs) }, Modifier.padding(top = 24.dp).fillMaxWidth()) {
                    Text(stringResource(R.string.find_all, details.occurrences))
                }
            }
        }
    }
}

/** The text of a meaning as displayed: translated fields where available, else the English. */
private data class ShownSense(val glosses: String?, val definition: String?, val comment: String?, val domain: String?)

private fun Sense.shown(english: Boolean): ShownSense {
    val t = translation?.takeUnless { english }
    return ShownSense(
        glosses = t?.glosses ?: glosses,
        definition = t?.definition ?: definition,
        comment = t?.comment ?: comment,
        domain = t?.domain ?: domain,
    )
}

/** Tells the reader where translated meanings come from, with a switch to the English original. */
@Composable
private fun TranslationBanner(source: String, english: Boolean, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val label = when (source) {
        "machine" -> R.string.machine_translated
        "reviewed" -> R.string.reviewed_translation
        else -> R.string.official_translation
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(label),
            Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            color = if (source == "machine") colors.tertiary else colors.onSurfaceVariant,
        )
        TextButton(onClick = onToggle) {
            Text(stringResource(if (english) R.string.show_translation else R.string.show_english))
        }
    }
}

/** Glosses, definition, topic area and frequency of one meaning. */
@Composable
private fun SenseText(sense: ShownSense, occurrences: Int, emphasis: Boolean) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    sense.glosses?.let {
        Text(it, style = if (emphasis) type.titleMedium else type.titleSmall, color = colors.primary)
    }
    sense.definition?.let { Text(it, style = if (emphasis) type.bodyLarge else type.bodyMedium) }
    val meta = listOfNotNull(sense.domain, stringResource(R.string.times_with_meaning, occurrences)).joinToString(" · ")
    Text(meta, style = type.labelMedium, color = colors.onSurfaceVariant)
}

@Composable
private fun SpeakButton(description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.padding(start = 8.dp)) {
        Icon(painterResource(R.drawable.ic_volume_up), contentDescription = description, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun Section(title: String) {
    HorizontalDivider(Modifier.padding(top = 16.dp, bottom = 8.dp))
    // Not upper-cased: Greek/Hebrew words in titles keep their form, and most
    // scripts have no capitals anyway.
    Text(
        title,
        Modifier.semantics { heading() },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}
