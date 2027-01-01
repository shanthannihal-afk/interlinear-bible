package org.openinterlinear.bible.ui.bibles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.AppLanguage
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.BibleDownloads
import org.openinterlinear.bible.ui.theme.GoldProgress
import org.openinterlinear.bible.ui.theme.InkCard
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.uiLanguage

/** The download of the app's language, while it is wanted: it is not in the APK and not on the phone yet. */
@Composable
fun languageToDownload(container: AppContainer): BibleDownloads.Entry? {
    val lang = uiLanguage()
    val entry = remember(lang) { container.downloads.language(lang) }
    val states by container.downloads.states.collectAsStateWithLifecycle()
    return entry?.takeIf { states[lang] != null && states[lang] != BibleDownloads.State.Downloaded }
}

/** Offers [entry], the language the app is shown in: its Bible, the meanings and the texts of all pages, in one download. */
@Composable
fun LanguageCard(container: AppContainer, entry: BibleDownloads.Entry, modifier: Modifier = Modifier) {
    val downloads = container.downloads
    val states by downloads.states.collectAsStateWithLifecycle()
    val failure by downloads.failures.collectAsStateWithLifecycle()
    val name = AppLanguage.nativeName(entry.lang)
    val size = stringResource(R.string.bibles_size_mb, entry.size / 1_000_000f)
    val downloading = states[entry.key] as? BibleDownloads.State.Downloading
    InkCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.language_get, name), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.language_get_about, name), style = MaterialTheme.typography.bodyMedium)
            if (failure?.first == entry.key && downloading == null) {
                Text(
                    stringResource(if (failure?.second == BibleDownloads.Problem.NETWORK) R.string.bibles_error_network else R.string.bibles_error_damaged),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (downloading != null) {
                GoldProgress(downloading.progress, Modifier.padding(top = 4.dp))
                Pill(stringResource(R.string.bibles_stop), onClick = { downloads.cancel(entry.key) })
            } else {
                Pill(stringResource(R.string.objects_download, size), onClick = { downloads.clearFailure(); downloads.download(entry.key) })
            }
        }
    }
}
