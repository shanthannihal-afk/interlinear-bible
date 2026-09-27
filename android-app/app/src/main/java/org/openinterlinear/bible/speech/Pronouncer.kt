package org.openinterlinear.bible.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Speaks Hebrew and Greek with the phone's text-to-speech voices (modern Israeli
 * Hebrew / modern Greek). Nothing is bundled and nothing leaves the device.
 */
class Pronouncer(context: Context) {
    enum class Result { SPOKEN, NO_VOICE, NO_ENGINE }

    private val appContext = context.applicationContext
    private val ready = CompletableDeferred<Boolean>()
    private var engine: TextToSpeech? = null

    /** Call on the main thread. */
    suspend fun speak(text: String, lang: Char, rate: Float): Result {
        if (text.isBlank()) return Result.SPOKEN
        val tts = engine ?: TextToSpeech(appContext) { status ->
            ready.complete(status == TextToSpeech.SUCCESS)
        }.also { engine = it }
        val ok = withTimeoutOrNull(5_000) { ready.await() } ?: false
        if (!ok) return Result.NO_ENGINE

        val locale = if (lang == 'G') GREEK else HEBREW
        if (tts.isLanguageAvailable(locale) < TextToSpeech.LANG_AVAILABLE) return Result.NO_VOICE
        tts.language = locale
        tts.setSpeechRate(rate)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pronounce")
        return Result.SPOKEN
    }

    fun stop() {
        engine?.stop()
    }

    companion object {
        val HEBREW: Locale = Locale.forLanguageTag("he-IL")
        val GREEK: Locale = Locale.forLanguageTag("el-GR")

        fun languageName(lang: Char) = if (lang == 'G') "Greek" else "Hebrew"
    }
}
