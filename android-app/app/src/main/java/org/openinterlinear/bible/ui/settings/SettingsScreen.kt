package org.openinterlinear.bible.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.uiLanguage
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.AppLanguage
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.FontChoice
import org.openinterlinear.bible.data.NtText
import org.openinterlinear.bible.data.PackInfo
import org.openinterlinear.bible.data.Settings
import org.openinterlinear.bible.data.Spacing
import org.openinterlinear.bible.data.ThemeMode
import org.openinterlinear.bible.data.Word
import org.openinterlinear.bible.speech.openVoiceSettings
import org.openinterlinear.bible.speech.rememberSpeaker
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.ChoiceChips
import org.openinterlinear.bible.ui.reader.WordCard
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.LinkText
import org.openinterlinear.bible.ui.theme.Rule
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.bibles.LanguageCard
import org.openinterlinear.bible.ui.bibles.languageToDownload
import org.openinterlinear.bible.ui.theme.SectionTitle

@Composable
fun SettingsScreen(container: AppContainer, onBack: (() -> Unit)?, onAbout: () -> Unit, onTerms: () -> Unit, onPrivacy: () -> Unit, onReport: () -> Unit, onBibles: () -> Unit) {
    val settings by container.settings.state.collectAsStateWithLifecycle()
    val changes by container.downloads.changes.collectAsStateWithLifecycle()
    val packs by produceState(emptyList<PackInfo>(), changes) { value = container.repository.packs() }
    val texts by produceState(emptySet<String>(), changes) { value = container.repository.verseTextOptions().map { it.key }.toSet() }
    val shownIn = uiLanguage()
    val update = container.settings::update
    val context = LocalContext.current
    val activity = LocalActivity.current
    val speak = rememberSpeaker(container.pronouncer, settings.speechRate)
    val appLanguage = remember { AppLanguage.current(context) }
    val tipsDismissed by container.settings.tipsDismissed.collectAsStateWithLifecycle()
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }

    val bar = rememberBarScroll()
    PageScaffold(
        Modifier.barScroll(bar),
        topBar = { BackTopBar(stringResource(R.string.action_settings), onBack, bar, eyebrow = stringResource(R.string.app_name)) },
    ) { padding ->
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
        ) {
            Heading(stringResource(R.string.app_language), rule = false)
            ChoiceChips(
                options = listOf("" to stringResource(R.string.app_language_phone)) +
                    AppLanguage.supported.map { it to AppLanguage.nativeName(it) },
                selected = appLanguage,
                onSelect = { tag ->
                    // Someone switching the app to Telugu most likely wants Telugu verses and
                    // meanings too, and their English Bible again when they switch back.
                    val to = AppLanguage.shown(context, tag)
                    val glosses = packs.filter { it.hasGlosses }.map { it.lang }.toSet()
                    val last = container.settings.lastTextIn(to)
                    update { it.followLanguage(AppLanguage.orEnglish(shownIn), to, texts, glosses, last) }
                    activity?.let { AppLanguage.set(it, tag) }
                },
            )
            languageToDownload(container)?.let { LanguageCard(container, it, Modifier.padding(top = 12.dp)) }
            // The Bible text and meaning languages are switched while reading (the 文A button).
            Note(stringResource(R.string.languages_hint))

            Heading(stringResource(R.string.bibles_title))
            LinkText(stringResource(R.string.bibles_settings_link), onBibles)

            Heading(stringResource(R.string.nt_text))
            ChoiceChips(
                options = NtText.entries.map { it to stringResource(it.label) },
                selected = settings.ntText,
                onSelect = { text -> update { it.copy(ntText = text) } },
            )

            Heading(stringResource(R.string.appearance))
            ChoiceChips(
                options = ThemeMode.entries.map { it to stringResource(it.label) },
                selected = settings.themeMode,
                onSelect = { mode -> update { it.copy(themeMode = mode) } },
            )
            Toggle(
                stringResource(R.string.high_contrast),
                settings.highContrast,
                description = stringResource(R.string.high_contrast_desc),
            ) { v -> update { it.copy(highContrast = v) } }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Toggle(
                    stringResource(R.string.wallpaper_colours),
                    settings.dynamicColor,
                    description = stringResource(
                        if (settings.highContrast) R.string.wallpaper_colours_off else R.string.wallpaper_colours_desc,
                    ),
                    enabled = !settings.highContrast,
                ) { v -> update { it.copy(dynamicColor = v) } }
            }

            Heading(stringResource(R.string.reading_accessibility))
            SamplePreview(settings)
            Text(
                stringResource(R.string.text_size_value, (settings.textScale * 100).toInt()),
                style = MaterialTheme.typography.labelLarge,
            )
            val textSizeLabel = stringResource(R.string.text_size)
            Slider(
                value = settings.textScale,
                onValueChange = { v -> update { it.copy(textScale = v) } },
                valueRange = 0.8f..2f,
                steps = 11,
                modifier = Modifier.semantics { contentDescription = textSizeLabel },
            )
            Toggle(stringResource(R.string.bold_text), settings.boldText) { v -> update { it.copy(boldText = v) } }
            Label(stringResource(R.string.spacing))
            ChoiceChips(
                options = Spacing.entries.map { it to stringResource(it.label) },
                selected = settings.spacing,
                onSelect = { s -> update { it.copy(spacing = s) } },
            )
            Label(stringResource(R.string.reading_font))
            ChoiceChips(
                options = FontChoice.entries.map { it to stringResource(it.label) },
                selected = settings.readingFont,
                onSelect = { f -> update { it.copy(readingFont = f) } },
            )
            Label(stringResource(R.string.original_font))
            ChoiceChips(
                options = FontChoice.entries.map { it to stringResource(it.label) },
                selected = settings.originalFont,
                onSelect = { f -> update { it.copy(originalFont = f) } },
            )
            Note(stringResource(R.string.accessibility_tip))

            Heading(stringResource(R.string.show))
            Toggle(stringResource(R.string.show_verse_text), settings.showVerseText) { v -> update { it.copy(showVerseText = v) } }
            Toggle(stringResource(R.string.show_translit), settings.showTranslit) { v -> update { it.copy(showTranslit = v) } }
            Toggle(stringResource(R.string.show_strongs), settings.showStrongs) { v -> update { it.copy(showStrongs = v) } }
            Toggle(stringResource(R.string.show_morph), settings.showMorph) { v -> update { it.copy(showMorph = v) } }
            Toggle(stringResource(R.string.show_cantillation), settings.showCantillation) { v ->
                update { it.copy(showCantillation = v) }
            }

            Heading(stringResource(R.string.pronunciation))
            Note(stringResource(R.string.pronunciation_desc))
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { speak(HEBREW_SAMPLE, 'H') }) { Text(stringResource(R.string.try_hebrew)) }
                OutlinedButton(onClick = { speak(GREEK_SAMPLE, 'G') }) { Text(stringResource(R.string.try_greek)) }
            }
            LinkText(stringResource(R.string.phone_voice_settings), { openVoiceSettings(context) })
            Text(
                stringResource(R.string.speed_value, (settings.speechRate * 100).toInt()),
                style = MaterialTheme.typography.labelMedium,
            )
            val speedLabel = stringResource(R.string.speed)
            Slider(
                value = settings.speechRate,
                onValueChange = { v -> update { it.copy(speechRate = v) } },
                valueRange = 0.5f..1.25f,
                steps = 5,
                modifier = Modifier.semantics { contentDescription = speedLabel },
            )

            Heading(stringResource(R.string.support))
            Pill(stringResource(R.string.report_title), onReport, icon = rememberVectorPainter(Icons.Default.Email))

            Heading(stringResource(R.string.about_credits))
            LinkText(stringResource(R.string.about_credits_link), onAbout)
            LinkText(stringResource(R.string.terms_title), onTerms)
            LinkText(stringResource(R.string.privacy_title), onPrivacy)
            if (tipsDismissed) LinkText(stringResource(R.string.tips_show_again), { container.settings.setTipsDismissed(false) })
            Text(
                stringResource(R.string.app_version, version),
                Modifier.padding(top = 8.dp, bottom = 16.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// Genesis 1:1 and John 1:1, already in speakable form.
private const val HEBREW_SAMPLE = "בְּרֵאשִׁית בָּרָא אֱלֹהִים אֵת הַשָּׁמַיִם וְאֵת הָאָרֶץ"
private const val GREEK_SAMPLE = "Εν αρχή ην ο λόγος"

@Composable
private fun Heading(text: String, rule: Boolean = true) {
    if (rule) Rule(Modifier.padding(top = 24.dp))
    SectionTitle(text, Modifier.padding(top = if (rule) 16.dp else 4.dp, bottom = 8.dp))
}

@Composable
private fun Label(text: String) {
    Text(text, Modifier.padding(top = 12.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge)
}

@Composable
private fun Note(text: String) {
    Text(
        text,
        Modifier.padding(top = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private val SAMPLE_WORDS = listOf(
    // בְּ/רֵאשִׁ֖ית (Gen 1:1) and λόγος (John 1:1)
    Word(0, 'H', "בְּ/רֵאשִׁ֖ית", "bereshit", "be·re·SHEET",
        "in/ beginning", "H7225G", "HR/Ncfsa", null, "L", null),
    Word(1, 'G', "λόγος", "logos", "LO·gos", "word", "G3056", "N-NSM", 1, "NKO", null),
)

/** Live preview of the reader with the current display settings. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SamplePreview(settings: Settings) {
    Surface(
        Modifier.fillMaxWidth().padding(bottom = 12.dp),
        shape = Codex.leaf,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                stringResource(R.string.preview),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.preview_sentence),
                style = MaterialTheme.typography.bodyLarge,
                fontSize = 16.sp * settings.textScale,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp * settings.spacing.factor)) {
                for (word in SAMPLE_WORDS) WordCard(word, settings, onClick = {})
            }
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
