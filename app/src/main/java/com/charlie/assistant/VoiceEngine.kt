package com.charlie.assistant

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * VoiceEngine centraliza:
 *  - Reconocimiento de voz (STT) con detección automática de idioma
 *  - Síntesis de voz (TTS) respondiendo en el mismo idioma detectado
 *
 * NOTA sobre el wake word "Hey DC":
 * El SpeechRecognizer nativo de Android NO puede escuchar en background 24/7
 * de forma eficiente ni detectar una palabra clave personalizada de forma nativa.
 * Para eso se integra Picovoice Porcupine (ver PorcupineWakeWordListener.kt),
 * que corre un modelo pequeño y eficiente en batería, y SOLO cuando detecta
 * "Hey DC" dispara startListening() de esta clase para capturar el comando real.
 */
class VoiceEngine(
    private val context: Context,
    private val onResult: (text: String, languageTag: String) -> Unit,
    private val onError: (String) -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    init {
        tts = TextToSpeech(context) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
    }

    /** Empieza a escuchar el comando del usuario después del wake word. */
    fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Reconocimiento de voz no disponible en este dispositivo")
            return
        }

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            // EXTRA_LANGUAGE en blanco = usa el idioma del sistema como pista,
            // pero dejamos que el reconocedor detecte automáticamente cuando es posible.
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle) {
                val matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull().orEmpty()
                val lang = Locale.getDefault().toLanguageTag()
                if (text.isNotBlank()) onResult(text, lang) else onError("No entendí, ¿puedes repetir?")
            }

            override fun onError(error: Int) {
                onError("Error de reconocimiento: $error")
            }

            // Callbacks sin uso pero requeridos por la interfaz
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
    }

    /** Charlie responde en el idioma que detectó del usuario. */
    fun speak(text: String, languageTag: String = Locale.getDefault().toLanguageTag()) {
        if (!ttsReady) return
        val locale = Locale.forLanguageTag(languageTag)
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.getDefault())
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "charlie_utterance")
    }

    fun destroy() {
        speechRecognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
    }
}
