package org.openinterlinear.bible.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import org.openinterlinear.bible.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackTopBar(title: String, onBack: () -> Unit) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
        },
    )
}

/** Language the UI is shown in ("en", "te", …); used to pick localized book names. */
@Composable
fun uiLanguage(): String = LocalConfiguration.current.locales[0].language

/** "Hebrew" or "Greek" in the UI language. */
@Composable
fun languageName(lang: Char): String = stringResource(if (lang == 'G') R.string.lang_greek else R.string.lang_hebrew)
