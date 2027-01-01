package org.openinterlinear.bible.ui.about

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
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
import org.openinterlinear.bible.data.Maker
import org.openinterlinear.bible.data.PackInfo
import org.openinterlinear.bible.data.VerseTextInfo
import org.openinterlinear.bible.data.SourceInfo
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.LinkText
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.Rule
import org.openinterlinear.bible.ui.theme.page
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.SectionTitle
import org.openinterlinear.bible.ui.uiLanguage

/** Credits everybody whose work is in the app: the texts and data, the pictures, and the software. */
@Composable
fun AboutScreen(container: AppContainer, onBack: () -> Unit, onTerms: () -> Unit, onReport: () -> Unit) {
    val lang = uiLanguage()
    val sources by produceState(emptyList<SourceInfo>()) { value = container.repository.sources() }
    val packs by produceState(emptyList<PackInfo>()) { value = container.repository.packs() }
    // The extra Bibles (KJV, WEB, LSV, Telugu OTCV); the BSB and the packs are credited above.
    val texts by produceState(emptyList<VerseTextInfo>()) {
        value = container.repository.verseTextOptions().filter { '-' in it.key }
    }
    val makers by produceState(emptyList<Maker>() to emptyList<Maker>(), lang) {
        value = container.objects.makers(lang, container.repository.atlas(lang).places.mapValues { it.value.name })
    }
    val type = MaterialTheme.typography

    val bar = rememberBarScroll()
    PageScaffold(Modifier.barScroll(bar), topBar = { BackTopBar(stringResource(R.string.action_about), onBack, bar) }) { padding ->
        LazyColumn(
            contentPadding = padding.page(top = 16.dp, bottom = 32.dp),
        ) {
            item {
                Glory()
                Text(stringResource(R.string.app_name), Modifier.padding(top = 16.dp), style = type.headlineMedium)
                Text(
                    stringResource(R.string.about_text),
                    Modifier.padding(vertical = 8.dp),
                    style = type.bodyMedium,
                )
                Text(stringResource(R.string.about_licenses), style = type.bodyMedium)
                val uri = LocalUriHandler.current
                LinkText(stringResource(R.string.terms_title), onTerms)
                LinkText(stringResource(R.string.report_title), onReport)
                LinkText("GNU GPL v3", { runCatching { uri.openUri("https://www.gnu.org/licenses/gpl-3.0.html") } })
                LinkText("CC BY-SA 4.0", { runCatching { uri.openUri("https://creativecommons.org/licenses/by-sa/4.0/") } })
            }
            item { SectionTitle(stringResource(R.string.sources), Modifier.padding(top = 24.dp, bottom = 8.dp)) }
            items(sources) { Credit(it.name, it.license, it.usage, it.url) }
            items(packs) { Credit(it.translation, it.license, it.copyright, it.url) }
            items(texts) { Credit(it.translation, it.license, it.copyright, it.url) }
            for ((title, some) in listOf(R.string.credits_pictures to makers.first, R.string.credits_software to makers.second)) {
                if (some.isEmpty()) continue
                item { SectionTitle(stringResource(title), Modifier.padding(top = 24.dp, bottom = 8.dp)) }
                items(some) { Thanks(it) }
            }
        }
    }
}

/** One maker, and each of their works with its licence and a link to where it comes from. */
@Composable
private fun Thanks(maker: Maker) {
    val type = MaterialTheme.typography
    val uri = LocalUriHandler.current
    Rule(Modifier.padding(vertical = 8.dp))
    Text(maker.name, style = type.titleSmall)
    for (w in maker.works) Text(
        "${w.name} · ${w.license}",
        Modifier.clickable(role = Role.Button) { runCatching { uri.openUri(w.page) } }.padding(vertical = 10.dp),
        style = type.bodySmall.copy(textDecoration = TextDecoration.Underline),
        color = MaterialTheme.colorScheme.primary,
    )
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
            Modifier.clickable(role = Role.Button) { runCatching { uri.openUri(url) } }.padding(vertical = 10.dp),
            style = type.bodySmall.copy(textDecoration = TextDecoration.Underline),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
