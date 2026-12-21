package com.myra.assistant

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

class VoiceManager(private val context: Context) {
    private var recognizer: SpeechRecognizer? = null
    private var ready = false
    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ready = true
                tts?.language = Locale("hi", "IN")
                val female = runCatching {
                    tts?.voices?.firstOrNull { it.locale.language == "hi" && it.name.contains("female", true) }
                }.getOrNull()
                if (female != null) tts?.voice = female
                tts?.setPitch(1.15f)
            }
        }
    }

    fun speak(text: String) {
        if (ready) tts?.speak(text.take(600), TextToSpeech.QUEUE_FLUSH, null, "myra")
    }

    fun listen(onResult: (String) -> Unit, onStatus: (String) -> Unit) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onStatus("Speech recognition not available")
            return
        }
        tts?.stop()
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = onStatus("Listening...")
                override fun onResults(results: Bundle?) {
                    onStatus("Online")
                    results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let(onResult)
                }
                override fun onError(error: Int) = onStatus("Voice error $error, tap again")
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN"))
        }
    }

    fun shutdown() {
        recognizer?.destroy()
        tts?.shutdown()
    }
}
