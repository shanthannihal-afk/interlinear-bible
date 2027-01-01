package org.openinterlinear.bible

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.openinterlinear.bible.data.ThemeMode
import org.openinterlinear.bible.notify.Reminders
import org.openinterlinear.bible.ui.AppNavHost
import org.openinterlinear.bible.ui.about.FirstPage
import org.openinterlinear.bible.ui.about.ReportScreen
import org.openinterlinear.bible.ui.theme.BibleTheme
import org.openinterlinear.bible.ui.theme.Pill
import org.openinterlinear.bible.ui.theme.WithKeys

class MainActivity : ComponentActivity() {
    /** A screen to open, from the reading reminder; cleared once shown. */
    private var openRequest by mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRequest = intent.getStringExtra(Reminders.EXTRA_OPEN)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openRequest = intent.getStringExtra(Reminders.EXTRA_OPEN)
        val container = (application as BibleApp).container
        setContent {
            val settings by container.settings.state.collectAsStateWithLifecycle()
            val dark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Status/navigation bar icons follow the app theme, not just the system one.
            DisposableEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            BibleTheme(
                dark = dark,
                dynamicColor = settings.dynamicColor,
                highContrast = settings.highContrast,
                boldText = settings.boldText,
                readingFont = settings.readingFont,
            ) {
                Surface(Modifier.fillMaxSize()) {
                    WithKeys { InstallGate(container) { AppNavHost(container, openRequest, onOpened = { openRequest = null }) } }
                }
            }
        }
    }
}

/** Copies the bundled databases on first launch, behind the first page with the terms; then shows the app. */
@Composable
private fun InstallGate(container: AppContainer, content: @Composable () -> Unit) {
    var result by remember { mutableStateOf(if (container.repository.installed) Result.success(Unit) else null) }
    LaunchedEffect(Unit) { if (result == null) result = runCatching { container.repository.install() } }

    val termsSeen by container.settings.termsSeen.collectAsStateWithLifecycle()
    var reporting by rememberSaveable { mutableStateOf(false) }

    val r = result
    when {
        !termsSeen -> FirstPage(onDone = container.settings::setTermsSeen)
        r == null -> Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator()
            Text(stringResource(R.string.preparing), Modifier.padding(top = 16.dp))
        }
        r.isFailure && reporting -> ReportScreen(container.settings.state.value, onBack = { reporting = false })
        r.isFailure -> Column(Modifier.safeDrawingPadding().padding(24.dp)) {
            Text(stringResource(R.string.load_error, r.exceptionOrNull()?.message.orEmpty()), color = MaterialTheme.colorScheme.error)
            Pill(stringResource(R.string.report_title), { reporting = true }, Modifier.padding(top = 16.dp))
        }
        else -> content()
    }
}
