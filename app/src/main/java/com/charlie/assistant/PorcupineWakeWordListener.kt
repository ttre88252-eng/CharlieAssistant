package com.charlie.assistant

import ai.picovoice.porcupine.Porcupine
import ai.picovoice.porcupine.PorcupineManager
import ai.picovoice.porcupine.PorcupineManagerCallback
import android.content.Context
import android.util.Log

/**
 * Escucha continuamente en background la palabra clave "Hey DC".
 *
 * PASOS PARA CONFIGURAR (fuera de este código):
 * 1. Crea cuenta gratis en https://console.picovoice.ai
 * 2. Entrena una wake word personalizada -> escribe "Hey DC" (o similar en inglés)
 *    y descarga el archivo .ppn para Android
 * 3. Copia el .ppn a app/src/main/assets/hey_dc_android.ppn
 * 4. Agrega tu AccessKey de Picovoice abajo
 * 5. Agrega la dependencia en build.gradle:
 *    implementation 'ai.picovoice:porcupine-android:3.0.+'
 *
 * IMPORTANTE: "Hey DC" en inglés se pronuncia /heɪ diː siː/. Si el modelo
 * entrenado no detecta bien, prueba variantes fonéticas en la consola de Picovoice.
 */
class PorcupineWakeWordListener(
    private val context: Context,
    private val accessKey: String, // Tu AccessKey de Picovoice
    private val onWakeWordDetected: () -> Unit
) {
    private var porcupineManager: PorcupineManager? = null

    fun start() {
        try {
            porcupineManager = PorcupineManager.Builder()
                .setAccessKey(accessKey)
                .setKeywordPath("hey_dc_android.ppn") // desde assets/
                .setSensitivity(0.6f) // 0.0 - 1.0, más alto = más sensible (más falsos positivos)
                .build(context, object : PorcupineManagerCallback {
                    override fun invoke(keywordIndex: Int) {
                        Log.d("Charlie", "Wake word 'Hey DC' detectado")
                        onWakeWordDetected()
                    }
                })
            porcupineManager?.start()
        } catch (e: Exception) {
            Log.e("Charlie", "Error iniciando Porcupine: ${e.message}")
        }
    }

    fun stop() {
        porcupineManager?.stop()
        porcupineManager?.delete()
    }
}
