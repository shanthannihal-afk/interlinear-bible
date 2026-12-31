package org.openinterlinear.bible.ui.reader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.unit.dp
import org.openinterlinear.bible.AppLanguage
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Sense
import org.openinterlinear.bible.data.Settings
import org.openinterlinear.bible.data.WordDetails
import org.openinterlinear.bible.text.Display
import org.openinterlinear.bible.text.WordSource
import org.openinterlinear.bible.ui.ChoiceChips
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.Rule
import org.openinterlinear.bible.ui.theme.family
import org.openinterlinear.bible.ui.theme.languageAccent
import org.openinterlinear.bible.ui.theme.SectionTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordSheet(
    details: WordDetails,
    settings: Settings,
    /** Language the meanings are shown in, and the ones available to switch to. */
    meaningLang: String,
    meaningLanguages: List<String>,
    onMeaningLang: (String) -> Unit,
    onSpeak: (text: String, lang: Char) -> Unit,
    onDismiss: () -> Unit,
    onFindAll: (strongs: String) -> Unit,
    /** The person the word names, if it is a name: (id, name in the reader's language). */
    person: Pair<Int, String>? = null,
    onPerson: (Int) -> Unit = {},
) {
    val word = details.word
    val lex = details.lexicon
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surfaceContainerLow) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    Display.original(word, settings.showCantillation),
                    style = type.displaySmall,
                    fontFamily = settings.originalFont.family,
                    color = languageAccent(word.isHebrew),
                )
                SpeakButton(stringResource(R.string.pronounce_word)) { onSpeak(Display.speakable(word.text, word.lang), word.lang) }
            }
            word.translit?.let { Text(it, style = type.titleMedium, fontStyle = FontStyle.Italic, color = colors.onSurfaceVariant) }
            word.pron?.let { Text(stringResource(R.string.say_it, it), style = type.bodyMedium, color = colors.onSurfaceVariant) }
            Text("“${Display.gloss(word.gloss)}”", style = type.titleMedium, color = colors.primary)
            // What the signs in it mean, as the makers of the word list explain them.
            for ((sign, says) in listOf("<obj.>" to R.string.word_sign_object, "<" to R.string.word_sign_round, "[" to R.string.word_sign_square)) {
                if (sign in if (sign == "<") word.gloss.replace("<obj.>", "") else word.gloss) {
                    Text(stringResource(says), style = type.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            // Every place this word is used: the main way on from a word, so it comes first.
            val strongs = word.strongs
            if (strongs != null && details.occurrences > 1) {
                Pill(
                    stringResource(R.string.find_all, details.occurrences),
                    { onFindAll(strongs) },
                    Modifier.padding(top = Codex.space.m),
                    icon = rememberVectorPainter(Icons.Default.Search),
                    emphasized = true,
                )
            }
            person?.let { (id, name) ->
                Pill(
                    stringResource(R.string.family_word_person, name),
                    { onPerson(id) },
                    Modifier.padding(top = Codex.space.s),
                    icon = painterResource(R.drawable.ic_tree),
                )
            }

            // Meanings can be read in any bundled language, switched right here; say where a
            // translation comes from (machine, reviewed, official).
            val translations = details.allSenses.mapNotNull { it.translation }
            val hasMeanings = details.senses.isNotEmpty() || details.otherSenses.isNotEmpty()
            if (hasMeanings && meaningLanguages.size > 1) {
                Text(stringResource(R.string.meanings_language), Modifier.padding(top = 16.dp, bottom = 4.dp), style = type.labelLarge)
                ChoiceChips(meaningLanguages.map { it to languageLabel(it) }, meaningLang, onMeaningLang)
                val source = when {
                    translations.isEmpty() -> null
                    translations.any { it.isMachine } -> "machine"
                    else -> translations.first().source
                }
                source?.let { SourceLabel(it) }
            }

            details.senses.firstOrNull()?.let { here ->
                Section(stringResource(R.string.meaning_here))
                SenseText(here.shown(), here.occurrences, emphasis = true)
                details.senses.getOrNull(1)?.let { alt ->
                    Text(stringResource(R.string.also_possible), Modifier.padding(top = 8.dp), style = type.labelLarge)
                    SenseText(alt.shown(), alt.occurrences, emphasis = false)
                }
                here.shown().comment?.let { note ->
                    Section(stringResource(R.string.note))
                    Text(note, style = type.bodyMedium)
                }
            }
            details.relatedNote?.let { related ->
                related.shown().comment?.let { note ->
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
                    Column(Modifier.padding(vertical = 6.dp)) { SenseText(s.shown(), s.occurrences, emphasis = false) }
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
                val machineNote = if (translators.isNotEmpty()) {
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

        }
    }
}

/** The text of a meaning as displayed: translated fields where available, else the English. */
private data class ShownSense(val glosses: String?, val definition: String?, val comment: String?, val domain: String?)

private fun Sense.shown(): ShownSense {
    val t = translation
    return ShownSense(
        glosses = t?.glosses ?: glosses,
        definition = t?.definition ?: definition,
        comment = t?.comment ?: comment,
        domain = t?.domain ?: domain,
    )
}

/** "English", or a language's own name ("తెలుగు"). */
@Composable
private fun languageLabel(lang: String): String =
    if (lang == "en") stringResource(R.string.english) else AppLanguage.nativeName(lang)

/** Where the translated meanings come from: machine translation, a native reviewer, or UBS. */
@Composable
private fun SourceLabel(source: String) {
    val label = when (source) {
        "machine" -> R.string.machine_translated
        "reviewed" -> R.string.reviewed_translation
        else -> R.string.official_translation
    }
    Text(
        stringResource(label),
        Modifier.padding(top = 6.dp),
        style = MaterialTheme.typography.labelMedium,
        color = if (source == "machine") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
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
    Rule(Modifier.padding(top = 16.dp, bottom = 10.dp))
    SectionTitle(title)
    Spacer(Modifier.height(4.dp))
}
