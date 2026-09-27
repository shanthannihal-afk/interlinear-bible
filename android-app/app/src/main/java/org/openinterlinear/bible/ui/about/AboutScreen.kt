package org.openinterlinear.bible.ui.about

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.PackInfo
import org.openinterlinear.bible.data.SourceInfo
import org.openinterlinear.bible.ui.BackTopBar

/** Credits every data source, as their licenses require. */
@Composable
fun AboutScreen(container: AppContainer, onBack: () -> Unit) {
    val sources by produceState(emptyList<SourceInfo>()) { value = container.repository.sources() }
    val packs by produceState(emptyList<PackInfo>()) { value = container.repository.packs() }
    val type = MaterialTheme.typography

    Scaffold(topBar = { BackTopBar("About", onBack) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Text(stringResource(R.string.app_name), style = type.headlineSmall)
            Text(
                "Read the Bible word by word in Hebrew, Aramaic and Greek. Free for everyone: " +
                    "no ads, no tracking, works offline.",
                Modifier.padding(vertical = 8.dp),
                style = type.bodyMedium,
            )
            Text("App code: GNU GPL v3 or later. Bible data: CC BY-SA 4.0.", style = type.bodyMedium)

            Text("Sources", Modifier.padding(top = 24.dp, bottom = 8.dp), style = type.titleMedium)
            for (s in sources) {
                Credit(s.name, s.license, s.usage, s.url)
            }
            for (p in packs) {
                Credit(p.translation, p.license, p.copyright, p.url)
            }
        }
    }
}

@Composable
private fun Credit(name: String, license: String, detail: String, url: String) {
    val type = MaterialTheme.typography
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
    Text(name, style = type.titleSmall)
    Text(license, style = type.labelMedium, color = MaterialTheme.colorScheme.primary)
    if (detail.isNotBlank()) Text(detail, style = type.bodySmall)
    Text(url, style = type.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
