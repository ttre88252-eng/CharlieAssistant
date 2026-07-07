package com.charlie.assistant

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

/**
 * Servicio que mantiene a Charlie "vivo" en segundo plano:
 * - Corre el listener del wake word "Hey DC"
 * - Cuando lo detecta, activa VoiceEngine para escuchar el comando real
 * - Pasa el texto transcrito al CommandDispatcher para ejecutar la acción
 *
 * Debe correr como Foreground Service con notificación persistente,
 * porque Android mata servicios en background agresivamente para ahorrar batería.
 */
class CharlieForegroundService : Service() {

    private lateinit var voiceEngine: VoiceEngine
    private lateinit var dispatcher: CommandDispatcher
    private var wakeWordListener: PorcupineWakeWordListener? = null

    private val CHANNEL_ID = "charlie_channel"
    private val NOTIFICATION_ID = 1

    override fun onCreate() {
        super.onCreate()

        voiceEngine = VoiceEngine(
            context = this,
            onResult = { text, lang -> dispatcher.handle(text, lang) },
            onError = { msg -> voiceEngine.speak(msg) }
        )
        dispatcher = CommandDispatcher(this, voiceEngine)

        // Reemplaza "TU_ACCESS_KEY_DE_PICOVOICE" con tu key real de https://console.picovoice.ai
        wakeWordListener = PorcupineWakeWordListener(
            context = this,
            accessKey = "TU_ACCESS_KEY_DE_PICOVOICE"
        ) {
            // Se ejecuta cuando el usuario dice "Hey DC"
            voiceEngine.speak("Dime")
            voiceEngine.startListening()
        }

        startForeground(NOTIFICATION_ID, buildNotification())
        wakeWordListener?.start()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY // Android intenta reiniciar el servicio si el sistema lo mata
    }

    override fun onDestroy() {
        super.onDestroy()
        wakeWordListener?.stop()
        voiceEngine.destroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(): android.app.Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Charlie activo", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Charlie está escuchando")
            .setContentText("Di \"Hey DC\" para activar")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
    }
}
