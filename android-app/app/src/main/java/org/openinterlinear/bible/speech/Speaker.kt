package org.openinterlinear.bible.speech

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import org.openinterlinear.bible.R
import org.openinterlinear.bible.ui.languageName

/**
 * Returns a function that pronounces text, and shows a dialog explaining how to
 * install a voice when the phone has none for that language.
 */
@Composable
fun rememberSpeaker(pronouncer: Pronouncer, rate: Float): (text: String, lang: Char) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentRate by rememberUpdatedState(rate)
    var problem by remember { mutableStateOf<Pair<Pronouncer.Result, Char>?>(null) }

    DisposableEffect(pronouncer) { onDispose { pronouncer.stop() } }

    problem?.let { (result, lang) ->
        val language = languageName(lang)
        AlertDialog(
            onDismissRequest = { problem = null },
            title = {
                Text(
                    if (result == Pronouncer.Result.NO_VOICE) stringResource(R.string.voice_missing_title, language)
                    else stringResource(R.string.no_engine_title),
                )
            },
            text = {
                Text(
                    if (result == Pronouncer.Result.NO_VOICE) stringResource(R.string.voice_missing_text, language)
                    else stringResource(R.string.no_engine_text, language),
                )
            },
            confirmButton = {
                TextButton(onClick = { problem = null; openVoiceSettings(context) }) { Text(stringResource(R.string.open_voice_settings)) }
            },
            dismissButton = { TextButton(onClick = { problem = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    return remember(pronouncer) {
        { text, lang ->
            scope.launch {
                val result = pronouncer.speak(text, lang, currentRate)
                if (result != Pronouncer.Result.SPOKEN) problem = result to lang
            }
        }
    }
}

fun openVoiceSettings(context: Context) {
    val intents = listOf(
        Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA),
        Intent("com.android.settings.TTS_SETTINGS"),
    )
    for (intent in intents) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: ActivityNotFoundException) {
            // try the next one
        }
    }
}
