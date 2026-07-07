package com.charlie.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private val requiredPermissions = mutableListOf(
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.CAMERA,
        Manifest.permission.CALL_PHONE,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.SEND_SMS,
        Manifest.permission.READ_SMS
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
            add(Manifest.permission.READ_MEDIA_IMAGES)
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it }
        statusText.text = if (allGranted) {
            "Permisos básicos concedidos. Ahora activa Accesibilidad y Notificaciones abajo."
        } else {
            "Faltan permisos por conceder. Charlie no funcionará al 100% sin ellos."
        }
    }

    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // UI simple armada por código para que el proyecto compile sin XML de layout adicional
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        val title = TextView(this).apply {
            text = "Charlie — Configuración inicial"
            textSize = 20f
        }

        statusText = TextView(this).apply {
            text = "Presiona los botones en orden para dar todos los permisos necesarios."
            setPadding(0, 24, 0, 48)
        }

        val btnPermisosBasicos = Button(this).apply {
            text = "1. Conceder permisos básicos"
            setOnClickListener { permissionLauncher.launch(requiredPermissions.toTypedArray()) }
        }

        val btnAccesibilidad = Button(this).apply {
            text = "2. Activar servicio de Accesibilidad"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val btnNotificaciones = Button(this).apply {
            text = "3. Activar acceso a Notificaciones"
            setOnClickListener {
                startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
            }
        }

        val btnOverlay = Button(this).apply {
            text = "4. Permitir superposición (overlay)"
            setOnClickListener {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }
        }

        val btnIniciar = Button(this).apply {
            text = "5. Iniciar a Charlie"
            setOnClickListener {
                val serviceIntent = Intent(this@MainActivity, CharlieForegroundService::class.java)
                ContextCompat.startForegroundService(this@MainActivity, serviceIntent)
                statusText.text = "Charlie está activo. Di \"Hey DC\" para hablarle."
            }
        }

        layout.addView(title)
        layout.addView(statusText)
        layout.addView(btnPermisosBasicos)
        layout.addView(btnAccesibilidad)
        layout.addView(btnNotificaciones)
        layout.addView(btnOverlay)
        layout.addView(btnIniciar)

        setContentView(layout)
    }
}
