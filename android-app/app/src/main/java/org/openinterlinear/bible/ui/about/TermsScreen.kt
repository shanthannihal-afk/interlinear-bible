package org.openinterlinear.bible.ui.about

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.openinterlinear.bible.R
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.LinkText
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.SectionTitle
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.page
import org.openinterlinear.bible.ui.theme.rememberBarScroll

private val TERMS = listOf(
    R.string.terms_what_title to R.string.terms_what,
    R.string.terms_author_title to R.string.terms_author,
    R.string.terms_pictures_title to R.string.terms_pictures,
    R.string.terms_mistakes_title to R.string.terms_mistakes,
    R.string.terms_use_title to R.string.terms_use,
)

/** Whom the app is made for: the first words of the app, and of the pages about it. */
@Composable
fun Glory(modifier: Modifier = Modifier) {
    Text(stringResource(R.string.glory), modifier, style = MaterialTheme.typography.headlineSmall, color = Codex.colors.rubric)
}

@Composable
private fun Terms(onReport: (() -> Unit)? = null) {
    for ((title, text) in TERMS) {
        SectionTitle(stringResource(title), Modifier.padding(top = 20.dp, bottom = 4.dp))
        Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
        if (text == R.string.terms_mistakes && onReport != null) LinkText(stringResource(R.string.report_title), onReport)
    }
    Text(
        stringResource(R.string.about_licenses),
        Modifier.padding(top = 20.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun TermsScreen(onBack: () -> Unit, onReport: () -> Unit) {
    val bar = rememberBarScroll()
    PageScaffold(Modifier.barScroll(bar), topBar = { BackTopBar(stringResource(R.string.terms_title), onBack, bar) }) { padding ->
        Column(Modifier.verticalScroll(rememberScrollState()).padding(padding.page(top = 16.dp, bottom = 32.dp))) {
            Glory()
            Terms(onReport)
        }
    }
}

private const val PRIVACY = "https://github.com/shanthannihal-afk/interlinear-bible/blob/master/docs/privacy.md"

/** What the app does with the reader's data: nothing. In short here, in full online (docs/privacy.md). */
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val bar = rememberBarScroll()
    PageScaffold(Modifier.barScroll(bar), topBar = { BackTopBar(stringResource(R.string.privacy_title), onBack, bar) }) { padding ->
        Column(Modifier.verticalScroll(rememberScrollState()).padding(padding.page(top = 16.dp, bottom = 32.dp))) {
            for (text in listOf(R.string.privacy_nothing, R.string.privacy_phone, R.string.privacy_internet, R.string.privacy_report)) {
                Text(stringResource(text), Modifier.padding(bottom = 12.dp), style = MaterialTheme.typography.bodyMedium)
            }
            val uri = LocalUriHandler.current
            LinkText(stringResource(R.string.privacy_full), { runCatching { uri.openUri(PRIVACY) } })
        }
    }
}

/** The first page of the app, once: whom it is for, and the terms. */
@Composable
fun FirstPage(onDone: () -> Unit) {
    PageScaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding.page(top = 24.dp, bottom = 16.dp))) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Glory()
                Text(
                    stringResource(R.string.terms_title),
                    Modifier.padding(top = 24.dp).semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium,
                )
                Terms()
            }
            Button(onClick = onDone, Modifier.fillMaxWidth().padding(top = 12.dp), shape = Codex.pill) { Text(stringResource(R.string.terms_understood)) }
        }
    }
}
