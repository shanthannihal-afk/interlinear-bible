package org.openinterlinear.bible.ui.about

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.PackInfo
import org.openinterlinear.bible.data.VerseTextInfo
import org.openinterlinear.bible.data.SourceInfo
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.LinkText
import org.openinterlinear.bible.ui.theme.Rule
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.SectionTitle

/** Credits every data source, as their licenses require. */
@Composable
fun AboutScreen(container: AppContainer, onBack: () -> Unit) {
    val sources by produceState(emptyList<SourceInfo>()) { value = container.repository.sources() }
    val packs by produceState(emptyList<PackInfo>()) { value = container.repository.packs() }
    // The extra Bibles (KJV, WEB, LSV, Telugu OTCV); the BSB and the packs are credited above.
    val texts by produceState(emptyList<VerseTextInfo>()) {
        value = container.repository.verseTextOptions().filter { '-' in it.key }
    }
    val type = MaterialTheme.typography

    val bar = rememberBarScroll()
    Scaffold(Modifier.barScroll(bar), topBar = { BackTopBar(stringResource(R.string.action_about), onBack, bar) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Text(stringResource(R.string.app_name), style = type.headlineMedium)
            Text(
                stringResource(R.string.about_text),
                Modifier.padding(vertical = 8.dp),
                style = type.bodyMedium,
            )
            Text(stringResource(R.string.about_licenses), style = type.bodyMedium)
            val uri = LocalUriHandler.current
            LinkText("GNU GPL v3", { runCatching { uri.openUri("https://www.gnu.org/licenses/gpl-3.0.html") } })
            LinkText("CC BY-SA 4.0", { runCatching { uri.openUri("https://creativecommons.org/licenses/by-sa/4.0/") } })

            SectionTitle(stringResource(R.string.sources), Modifier.padding(top = 24.dp, bottom = 8.dp))
            for (s in sources) {
                Credit(s.name, s.license, s.usage, s.url)
            }
            for (p in packs) {
                Credit(p.translation, p.license, p.copyright, p.url)
            }
            for (t in texts) {
                Credit(t.translation, t.license, t.copyright, t.url)
            }
        }
    }
}

/** One source: its name, licence, what it provides, and a link to it. */
@Composable
private fun Credit(name: String, license: String, detail: String, url: String) {
    val type = MaterialTheme.typography
    val uri = LocalUriHandler.current
    Rule(Modifier.padding(vertical = 8.dp))
    Text(name, style = type.titleSmall)
    Text(license, style = type.labelMedium, color = Codex.colors.rubric)
    if (detail.isNotBlank()) Text(detail, style = type.bodySmall)
    if (url.startsWith("http")) {
        Text(
            url,
            Modifier.clickable(role = Role.Button) { runCatching { uri.openUri(url) } }.padding(vertical = 6.dp),
            style = type.bodySmall.copy(textDecoration = TextDecoration.Underline),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
