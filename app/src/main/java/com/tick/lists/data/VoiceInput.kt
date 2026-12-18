package com.tick.lists.data

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Hands-free entry: keeps listening phrase after phrase until you say "done" or tap stop.
 * Each finished phrase is passed to [onPhrase].
 */
class VoiceInput(private val context: Context) {
    var listening by mutableStateOf(false); private set
    var partial by mutableStateOf(""); private set
    var level by mutableFloatStateOf(0f); private set
    var message by mutableStateOf<String?>(null)

    /** Return true to keep listening, false to stop. */
    var onPhrase: (String) -> Boolean = { true }

    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var quietRounds = 0
    private var failures = 0

    val available: Boolean get() = SpeechRecognizer.isRecognitionAvailable(context)

    fun start() {
        if (listening) return
        if (!available) {
            message = "Speech recognition isn't available on this phone. Install or update the Google app."
            return
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).also { it.setRecognitionListener(listener) }
        }
        message = null
        quietRounds = 0
        failures = 0
        listening = true
        listen()
    }

    fun stop() {
        listening = false
        partial = ""
        level = 0f
        main.removeCallbacksAndMessages(null)
        runCatching { recognizer?.cancel() }
    }

    fun destroy() {
        stop()
        runCatching { recognizer?.destroy() }
        recognizer = null
    }

    private fun listen() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
        }
        runCatching { recognizer?.startListening(intent) }.onFailure { fail("Couldn't start the microphone.") }
    }

    private fun again(delay: Long = 150L) {
        main.removeCallbacksAndMessages(null)
        main.postDelayed({ if (listening) listen() }, delay)
    }

    private fun fail(text: String) {
        stop()
        message = text
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() { quietRounds = 0 }
        override fun onRmsChanged(rmsdB: Float) { level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f) }
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() { level = 0f }
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onPartialResults(partialResults: Bundle?) {
            val p = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (!p.isNullOrBlank()) partial = p
        }

        override fun onResults(results: Bundle?) {
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            partial = ""
            failures = 0
            if (!listening) return
            val keepGoing = if (text.isNotBlank()) onPhrase(text) else true
            if (keepGoing && listening) again() else stop()
        }

        override fun onError(error: Int) {
            if (!listening) return
            partial = ""
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    // Nothing heard. Keep waiting for a while, then switch off to save battery.
                    if (++quietRounds >= 6) { stop(); message = "Mic switched off after a quiet spell." } else again()
                }
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    fail("Tick needs microphone permission for voice entry.")
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    if (++failures >= 3) fail("Voice needs an internet connection on this phone.") else again(600)
                else ->
                    if (++failures >= 4) fail("The speech recogniser stopped responding. Tap the mic to try again.") else again(500)
            }
        }
    }
}
