package com.charlie.assistant.data

import android.content.Context
import android.content.Intent
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

sealed class VoiceEvent {
    object ListeningStarted : VoiceEvent()
    object ListeningEnded : VoiceEvent()
    data class Result(val text: String) : VoiceEvent()
    data class Error(val message: String) : VoiceEvent()
    object SpeakingStarted : VoiceEvent()
    object SpeakingEnded : VoiceEvent()
}

/**
 * Reemplaza SpeechRecognition/SpeechSynthesis del navegador por SpeechRecognizer/TextToSpeech
 * nativos de Android. Los mensajes de error replican el mapa ERROR_MESSAGES del prototipo.
 */
class VoiceManager(private val context: Context, private val onEvent: (VoiceEvent) -> Unit) {

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    fun init() {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val locale = Locale("es", "ES")
                val esVoice = tts?.voices?.firstOrNull { it.locale.language == "es" }
                if (esVoice != null) tts?.voice = esVoice else tts?.language = locale
                tts?.setSpeechRate(1.02f)
                tts?.setPitch(0.85f)
                ttsReady = true
            }
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) { onEvent(VoiceEvent.SpeakingStarted) }
            override fun onDone(utteranceId: String?) { onEvent(VoiceEvent.SpeakingEnded) }
            @Deprecated("required override")
            override fun onError(utteranceId: String?) { onEvent(VoiceEvent.SpeakingEnded) }
        })
    }

    fun hablar(texto: String) {
        val limpio = limpiarParaVoz(texto)
        if (limpio.isBlank() || !ttsReady) {
            onEvent(VoiceEvent.SpeakingEnded)
            return
        }
        tts?.speak(limpio, TextToSpeech.QUEUE_FLUSH, null, "charlie_utt_${System.currentTimeMillis()}")
    }

    fun detenerHabla() { tts?.stop() }

    fun escuchar() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onEvent(VoiceEvent.Error("Este dispositivo no admite reconocimiento de voz. Usá el campo de texto."))
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: android.os.Bundle?) { onEvent(VoiceEvent.ListeningStarted) }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { onEvent(VoiceEvent.ListeningEnded) }
                override fun onError(error: Int) {
                    onEvent(VoiceEvent.ListeningEnded)
                    val msg = mensajeError(error)
                    if (msg != null) onEvent(VoiceEvent.Error(msg))
                }
                override fun onResults(results: android.os.Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!text.isNullOrBlank()) onEvent(VoiceEvent.Result(text))
                }
                override fun onPartialResults(partialResults: android.os.Bundle?) {}
                override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        recognizer?.startListening(intent)
    }

    fun detenerEscucha() { recognizer?.stopListening() }

    fun liberar() {
        recognizer?.destroy()
        tts?.stop(); tts?.shutdown()
    }

    private fun mensajeError(error: Int): String? = when (error) {
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
            "Permiso de micrófono denegado. Activalo en Ajustes → Apps → CHARLIE → Permisos → Micrófono."
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            "No detecté ninguna voz. Intentá de nuevo y hablá justo después del tono."
        SpeechRecognizer.ERROR_AUDIO -> "No se encontró un micrófono disponible en este dispositivo."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Fallo de red durante el reconocimiento de voz. Revisá tu conexión a internet."
        SpeechRecognizer.ERROR_CLIENT -> null // cancelado por el propio usuario
        else -> "Error de reconocimiento de voz (código $error)."
    }

    // "Quita emojis y símbolos de markdown que la voz leería literal", igual que en el prototipo.
    private fun limpiarParaVoz(text: String): String = text
        .replace(Regex("[\\p{So}\\p{Cn}]"), "")
        .replace(Regex("[*_#`~]+"), "")
        .replace(Regex("\\s{2,}"), " ")
        .trim()
}
