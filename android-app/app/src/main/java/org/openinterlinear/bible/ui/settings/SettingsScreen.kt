package org.openinterlinear.bible.ui.settings

import android.os.Build
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import org.openinterlinear.bible.data.FontChoice
import org.openinterlinear.bible.data.Spacing
import org.openinterlinear.bible.data.ThemeMode
import org.openinterlinear.bible.data.Word
import org.openinterlinear.bible.ui.reader.WordCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.data.NtText
import org.openinterlinear.bible.data.PackInfo
import org.openinterlinear.bible.data.Settings
import org.openinterlinear.bible.speech.openVoiceSettings
import org.openinterlinear.bible.speech.rememberSpeaker
import org.openinterlinear.bible.ui.BackTopBar

@Composable
fun SettingsScreen(container: AppContainer, onBack: () -> Unit) {
    val settings by container.settings.state.collectAsStateWithLifecycle()
    val packs by produceState(emptyList<PackInfo>()) { value = container.repository.packs() }
    val update = container.settings::update
    val context = LocalContext.current
    val speak = rememberSpeaker(container.pronouncer, settings.speechRate)

    Scaffold(topBar = { BackTopBar("Settings", onBack) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Heading("Verse translation")
            Choices(
                options = listOf("en" to "English (BSB)") + packs.filter { it.hasVerses }.map { it.lang to it.name },
                selected = settings.verseLang,
                onSelect = { lang -> update { it.copy(verseLang = lang) } },
            )

            Heading("Word meanings")
            Choices(
                options = listOf("en" to "English") + packs.filter { it.hasGlosses }.map { it.lang to "${it.name} (NT)" },
                selected = settings.glossLang,
                onSelect = { lang -> update { it.copy(glossLang = lang) } },
            )

            Heading("New Testament Greek text")
            Choices(
                options = NtText.entries.map { it to it.label },
                selected = settings.ntText,
                onSelect = { text -> update { it.copy(ntText = text) } },
            )

            Heading("Appearance")
            Choices(
                options = ThemeMode.entries.map { it to it.label },
                selected = settings.themeMode,
                onSelect = { mode -> update { it.copy(themeMode = mode) } },
            )
            Toggle(
                "High contrast",
                settings.highContrast,
                description = "Black and white with stronger colours, for low vision",
            ) { v -> update { it.copy(highContrast = v) } }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Toggle(
                    "Wallpaper colours",
                    settings.dynamicColor,
                    description = if (settings.highContrast) "Off while high contrast is on" else "Match your phone's colour theme",
                    enabled = !settings.highContrast,
                ) { v -> update { it.copy(dynamicColor = v) } }
            }

            Heading("Reading & accessibility")
            SamplePreview(settings)
            Text("Text size ${"%.0f".format(settings.textScale * 100)}%", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = settings.textScale,
                onValueChange = { v -> update { it.copy(textScale = v) } },
                valueRange = 0.8f..2f,
                steps = 11,
                modifier = Modifier.semantics { contentDescription = "Text size" },
            )
            Toggle("Bold text", settings.boldText) { v -> update { it.copy(boldText = v) } }
            Label("Spacing between words and lines")
            Choices(
                options = Spacing.entries.map { it to it.label },
                selected = settings.spacing,
                onSelect = { s -> update { it.copy(spacing = s) } },
            )
            Label("Reading font")
            Choices(
                options = FontChoice.entries.map { it to it.label },
                selected = settings.readingFont,
                onSelect = { f -> update { it.copy(readingFont = f) } },
            )
            Label("Hebrew & Greek font")
            Choices(
                options = FontChoice.entries.map { it to it.label },
                selected = settings.originalFont,
                onSelect = { f -> update { it.copy(originalFont = f) } },
            )
            Text(
                "Tip: your phone's own font size and TalkBack screen reader also work in this app.",
                Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Heading("Show")
            Toggle("Full verse text", settings.showVerseText) { v -> update { it.copy(showVerseText = v) } }
            Toggle("Transliteration", settings.showTranslit) { v -> update { it.copy(showTranslit = v) } }
            Toggle("Strong's numbers", settings.showStrongs) { v -> update { it.copy(showStrongs = v) } }
            Toggle("Grammar codes", settings.showMorph) { v -> update { it.copy(showMorph = v) } }
            Toggle("Hebrew cantillation marks", settings.showCantillation) { v -> update { it.copy(showCantillation = v) } }

            Heading("Pronunciation")
            Text(
                "Uses your phone's Hebrew and Greek voices (modern Israeli Hebrew and modern Greek pronunciation).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { speak(HEBREW_SAMPLE, 'H') }) { Text("Try Hebrew") }
                OutlinedButton(onClick = { speak(GREEK_SAMPLE, 'G') }) { Text("Try Greek") }
            }
            TextButton(onClick = { openVoiceSettings(context) }) { Text("Phone voice settings") }
            Text("Speed ${"%.0f".format(settings.speechRate * 100)}%", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = settings.speechRate,
                onValueChange = { v -> update { it.copy(speechRate = v) } },
                valueRange = 0.5f..1.25f,
                steps = 5,
                modifier = Modifier.semantics { contentDescription = "Pronunciation speed" },
            )
        }
    }
}

// Genesis 1:1 and John 1:1, already in speakable form.
private const val HEBREW_SAMPLE = "בְּרֵאשִׁית בָּרָא אֱלֹהִים אֵת הַשָּׁמַיִם וְאֵת הָאָרֶץ"
private const val GREEK_SAMPLE = "Εν αρχή ην ο λόγος"

@Composable
private fun Heading(text: String) {
    Text(
        text,
        Modifier.padding(top = 24.dp, bottom = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun Label(text: String) {
    Text(text, Modifier.padding(top = 12.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge)
}

private val SAMPLE_WORDS = listOf(
    // בְּ/רֵאשִׁ֖ית (Gen 1:1) and λόγος (John 1:1)
    Word(0, 'H', "בְּ/רֵאשִׁ֖ית", "bereshit", "be·re·SHIT",
        "in/ beginning", "H7225G", "HR/Ncfsa", null, "L", null),
    Word(1, 'G', "λόγος", "logos", "LO·gos", "word", "G3056", "N-NSM", 1, "NKO", null),
)

/** Live preview of the reader with the current display settings. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SamplePreview(settings: Settings) {
    Surface(
        Modifier.fillMaxWidth().padding(bottom = 12.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(Modifier.padding(12.dp)) {
            Text("Preview", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "In the beginning was the Word.",
                style = MaterialTheme.typography.bodyLarge,
                fontSize = 16.sp * settings.textScale,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp * settings.spacing.factor)) {
                for (word in SAMPLE_WORDS) WordCard(word, settings, onClick = {})
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choices(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((value, label) in options) {
            FilterChip(selected = value == selected, onClick = { onSelect(value) }, label = { Text(label) })
        }
    }
}

/** A switch row; the whole row is one large touch target and one screen-reader item. */
@Composable
private fun Toggle(
    label: String,
    checked: Boolean,
    description: String? = null,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            description?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}
