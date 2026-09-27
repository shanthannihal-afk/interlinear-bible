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
import kotlinx.coroutines.launch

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
        val language = Pronouncer.languageName(lang)
        AlertDialog(
            onDismissRequest = { problem = null },
            title = { Text(if (result == Pronouncer.Result.NO_VOICE) "$language voice not installed" else "No speech engine") },
            text = {
                Text(
                    if (result == Pronouncer.Result.NO_VOICE) {
                        "To hear $language words, install the $language voice in your phone's text-to-speech settings. " +
                            "It works offline once downloaded."
                    } else {
                        "Your phone has no text-to-speech engine. Install \"Speech Services by Google\" " +
                            "(or another engine with $language) from your app store."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { problem = null; openVoiceSettings(context) }) { Text("Open voice settings") }
            },
            dismissButton = { TextButton(onClick = { problem = null }) { Text("Cancel") } },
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
