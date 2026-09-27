package org.openinterlinear.bible.ui.reader

import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.res.painterResource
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
                SpeakButton("Pronounce this word") { onSpeak(Display.speakable(word.text, word.lang), word.lang) }
            }
            word.translit?.let { Text(it, style = type.titleMedium, fontStyle = FontStyle.Italic, color = colors.onSurfaceVariant) }
            word.pron?.let { Text("Say it: $it", style = type.bodyMedium, color = colors.onSurfaceVariant) }
            Text("“${Display.gloss(word.gloss)}”", style = type.titleMedium, color = colors.primary)

            details.senses.firstOrNull()?.let { here ->
                Section("Meaning here")
                SenseText(here, emphasis = true)
                details.senses.getOrNull(1)?.let { alt ->
                    Text("Also possible here:", Modifier.padding(top = 8.dp), style = type.labelLarge)
                    SenseText(alt, emphasis = false)
                }
                here.comment?.let { note ->
                    Section("Note")
                    Text(note, style = type.bodyMedium)
                }
            }
            details.relatedNote?.let { (fromLemma, note) ->
                Section("Note, from", word = fromLemma)
                Text(note, style = type.bodyMedium)
            }

            if (lex != null) {
                Section("Dictionary form")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(lex.lemma, style = type.headlineSmall, fontFamily = settings.originalFont.family)
                    // Some lemmas list spelling variants ("Δαυείδ, Δαυίδ, Δαβίδ"); say the first.
                    SpeakButton("Pronounce the dictionary form") {
                        onSpeak(Display.speakable(lex.lemma.substringBefore(','), word.lang), word.lang)
                    }
                }
                val line = listOfNotNull(lex.translit, lex.strongs, "${details.occurrences}× in the Bible").joinToString(" · ")
                Text(line, style = type.bodyMedium, color = colors.onSurfaceVariant)
                Text(lex.gloss, style = type.titleMedium, modifier = Modifier.padding(top = 4.dp))
            }

            if (details.otherSenses.isNotEmpty()) {
                val lemma = details.senses.firstOrNull()?.lemma ?: details.otherSenses.first().lemma
                Section(if (details.senses.isEmpty()) "Possible meanings of" else "Other meanings of", word = lemma)
                var showAll by remember(details) { mutableStateOf(false) }
                val shown = if (showAll) details.otherSenses else details.otherSenses.take(3)
                for (s in shown) {
                    Column(Modifier.padding(vertical = 6.dp)) { SenseText(s, emphasis = false) }
                }
                if (details.otherSenses.size > 3) {
                    TextButton(onClick = { showAll = !showAll }) {
                        Text(if (showAll) "Show fewer" else "Show all ${details.otherSenses.size} meanings")
                    }
                }
            }

            if (details.senses.isNotEmpty() || details.otherSenses.isNotEmpty()) {
                Text(
                    "Meanings: UBS Dictionary of ${if (word.lang == 'G') "New Testament Greek" else "Biblical Hebrew"} (CC BY-SA 4.0)",
                    Modifier.padding(top = 8.dp),
                    style = type.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }

            if (details.parsing.isNotEmpty()) {
                Section("Grammar")
                for (p in details.parsing) {
                    Text(p.summary, style = type.bodyLarge)
                    p.meaning?.let { Text(it, style = type.bodySmall, color = colors.onSurfaceVariant) }
                }
            }

            val source = Display.source(word)
            if (source != null || word.note != null) {
                Section("Manuscripts")
                source?.let { Text(it, style = type.bodyMedium) }
                word.note?.let { Text("Variant: $it", style = type.bodySmall, color = colors.onSurfaceVariant) }
            }

            lex?.definition?.takeIf { it.isNotBlank() }?.let { html ->
                Section("Definition")
                Text(AnnotatedString.fromHtml(Display.lexiconHtml(html)), style = type.bodyMedium)
            }

            val strongs = word.strongs
            if (strongs != null && details.occurrences > 1) {
                Button(onClick = { onFindAll(strongs) }, Modifier.padding(top = 24.dp).fillMaxWidth()) {
                    Text("Find all ${details.occurrences} occurrences")
                }
            }
        }
    }
}

/** Glosses, definition, topic area and frequency of one meaning. */
@Composable
private fun SenseText(sense: Sense, emphasis: Boolean) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    sense.glosses?.let {
        Text(it, style = if (emphasis) type.titleMedium else type.titleSmall, color = colors.primary)
    }
    sense.definition?.let { Text(it, style = if (emphasis) type.bodyLarge else type.bodyMedium) }
    val meta = listOfNotNull(sense.domain, "${sense.occurrences}× with this meaning").joinToString(" · ")
    Text(meta, style = type.labelMedium, color = colors.onSurfaceVariant)
}

@Composable
private fun SpeakButton(description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.padding(start = 8.dp)) {
        Icon(painterResource(R.drawable.ic_volume_up), contentDescription = description, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun Section(title: String, word: String? = null) {
    HorizontalDivider(Modifier.padding(top = 16.dp, bottom = 8.dp))
    // Only the label is capitalised; Greek/Hebrew words keep their normal form.
    Text(
        title.uppercase() + (word?.let { " $it" } ?: ""),
        Modifier.semantics { heading() },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}
