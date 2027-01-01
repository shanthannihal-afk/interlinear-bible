package org.openinterlinear.bible.ui.about

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.openinterlinear.bible.CrashLog
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Report
import org.openinterlinear.bible.data.Settings
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.theme.InkCard
import org.openinterlinear.bible.ui.theme.PageScaffold
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.SectionTitle
import org.openinterlinear.bible.ui.theme.barScroll
import org.openinterlinear.bible.ui.theme.page
import org.openinterlinear.bible.ui.theme.rememberBarScroll
import org.openinterlinear.bible.ui.uiLanguage

/** The app and the phone, as far as they help to find a mistake. In English, for whoever mends it. */
private fun details(context: Context, settings: Settings, lang: String): String {
    val app = context.packageManager.getPackageInfo(context.packageName, 0)
    val screen = context.resources.configuration
    return listOf(
        "App: ${app.versionName} (${PackageInfoCompat.getLongVersionCode(app)})",
        "Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        "Phone: ${Build.MANUFACTURER} ${Build.MODEL}",
        "Screen: ${screen.screenWidthDp} x ${screen.screenHeightDp} dp, letters ${(screen.fontScale * 100).toInt()} %, in the app ${(settings.textScale * 100).toInt()} %",
        "Language: $lang",
        "Bible: ${settings.verseText}",
    ).joinToString("\n")
}

/** Tells the makers of the app about a mistake: the reader's words, and below them everything that goes along. */
@Composable
fun ReportScreen(settings: Settings, onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = uiLanguage()
    var words by rememberSaveable { mutableStateOf("") }
    var withCrash by rememberSaveable { mutableStateOf(true) }
    val crash by produceState<String?>(null) { value = withContext(Dispatchers.IO) { CrashLog.last(context) } }
    val details = remember(settings, lang) { details(context, settings, lang) } + (crash?.takeIf { withCrash }?.let { "\n\nLast crash: $it" } ?: "")
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val app = stringResource(R.string.app_name)
    val copied = stringResource(R.string.report_copied)
    val ready = words.isNotBlank()

    /** Opens the app that [intent] is for; on a phone without one the report is copied, to be sent in some other way. */
    fun open(intent: Intent) {
        if (runCatching { context.startActivity(intent) }.isSuccess) return
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(app, Report.body(words, details)))
        scope.launch { snackbar.showSnackbar(copied) }
    }

    val bar = rememberBarScroll()
    PageScaffold(
        Modifier.barScroll(bar),
        topBar = { BackTopBar(stringResource(R.string.report_title), onBack, bar) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.verticalScroll(rememberScrollState()).padding(padding.page(top = 16.dp, bottom = 32.dp))) {
            Text(stringResource(R.string.report_intro), style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = words,
                onValueChange = { words = it },
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                label = { Text(stringResource(R.string.report_what)) },
                supportingText = { Text(stringResource(R.string.report_hint)) },
                minLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            Pill(
                stringResource(R.string.report_email),
                onClick = { open(Intent(Intent.ACTION_SENDTO, Report.mailUrl(words, details, app).toUri())) },
                modifier = Modifier.padding(top = 12.dp),
                icon = rememberVectorPainter(Icons.Default.Email),
                emphasized = true,
                enabled = ready,
            )
            Pill(
                stringResource(R.string.report_github),
                onClick = { open(Intent(Intent.ACTION_VIEW, Report.issueUrl(words, details).toUri())) },
                modifier = Modifier.padding(top = 8.dp),
                icon = painterResource(R.drawable.ic_globe),
                enabled = ready,
            )
            Text(
                stringResource(R.string.report_github_note),
                Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Pill(
                stringResource(R.string.report_share),
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, "$app: ${Report.title(words)}")
                        .putExtra(Intent.EXTRA_TEXT, Report.body(words, details))
                    open(Intent.createChooser(send, null))
                },
                modifier = Modifier.padding(top = 8.dp),
                icon = rememberVectorPainter(Icons.Default.Share),
                enabled = ready,
            )
            SectionTitle(stringResource(R.string.report_details), Modifier.padding(top = 24.dp, bottom = 8.dp))
            if (crash != null) Row(
                Modifier.fillMaxWidth().toggleable(value = withCrash, role = Role.Switch, onValueChange = { withCrash = it }).padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.report_crash), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = withCrash, onCheckedChange = null)
            }
            InkCard { Text(details, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
