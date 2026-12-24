package org.openinterlinear.bible.ui

import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import java.time.ZoneId
import java.time.LocalDate
import java.time.Instant
import java.time.Duration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.openinterlinear.bible.R
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.CodexTopBar
import org.openinterlinear.bible.ui.theme.BarScroll

/**
 * A top bar with a back arrow, or none when [onBack] is null (a bottom-bar tab). Tabs pass
 * the app's name as [eyebrow], so every tab's title sits at the same height.
 */
@Composable
fun BackTopBar(title: String, onBack: (() -> Unit)?, scroll: BarScroll? = null, eyebrow: String? = null) =
    CodexTopBar(title, onBack, eyebrow = eyebrow, scroll = scroll)

/** One choice out of a few, as a wrapping row of chips. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceChips(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((value, label) in options) {
            FilterChip(selected = value == selected, onClick = { onSelect(value) }, label = { Text(label) }, shape = Codex.pill)
        }
    }
}

/** Today's date, kept right while the app stays open: checked on every return to it and at midnight. */
@Composable
fun rememberToday(): LocalDate {
    var today by remember { mutableStateOf(LocalDate.now()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        // Starts again on every return: a delay does not count the time the phone was asleep.
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                today = LocalDate.now()
                val midnight = today.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()
                delay(Duration.between(Instant.now(), midnight).toMillis().coerceAtLeast(0) + 500)
            }
        }
    }
    return today
}

/** Language the UI is shown in ("en", "te", …); used to pick localized book names. */
@Composable
fun uiLanguage(): String = LocalConfiguration.current.locales[0].language

/** "Hebrew" or "Greek" in the UI language. */
@Composable
fun languageName(lang: Char): String = stringResource(if (lang == 'G') R.string.lang_greek else R.string.lang_hebrew)
