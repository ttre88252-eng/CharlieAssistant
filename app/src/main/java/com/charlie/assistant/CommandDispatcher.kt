package com.charlie.assistant

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.service.notification.StatusBarNotification
import android.text.format.DateFormat
import java.util.Date

/**
 * CommandDispatcher recibe el texto ya transcrito (en cualquier idioma) y decide
 * qué acción ejecutar. En una versión completa, el texto se manda primero a un LLM
 * (API de Claude) con "tool use" para que el modelo decida la intención y los
 * parámetros (ver LlmRouter.kt). Aquí se muestran las acciones ya implementadas
 * de forma directa para que puedas probarlas sin depender todavía del LLM.
 */
class CommandDispatcher(private val context: Context, private val voiceEngine: VoiceEngine) {

    private val pm = context.packageManager

    fun handle(text: String, languageTag: String) {
        val lower = text.lowercase()

        when {
            // Abrir una app por nombre, ej: "abre WhatsApp" / "open WhatsApp"
            lower.contains("abre") || lower.contains("abrir") || lower.contains("open") ->
                openAppByName(extractAppName(text), languageTag)

            // Llamar a un contacto: "llama a Juan" / "call Juan"
            lower.contains("llama a") || lower.contains("llamar a") || lower.contains("call ") ->
                callContact(extractAfterKeyword(text, listOf("llama a", "llamar a", "call")), languageTag)

            // Buscar en internet
            lower.contains("busca") || lower.contains("buscar") || lower.contains("search") ->
                searchWeb(extractAfterKeyword(text, listOf("busca", "buscar", "search")), languageTag)

            // Tomar una foto
            lower.contains("foto") || lower.contains("photo") || lower.contains("picture") ->
                takePhoto(languageTag)

            // Qué hora es
            lower.contains("hora") || lower.contains("time") ->
                tellTime(languageTag)

            // Notificaciones
            lower.contains("notificaciones") || lower.contains("notifications") ->
                readNotifications(languageTag)

            else -> {
                // Aquí es donde en la versión completa se llama al LLM (LlmRouter)
                // para interpretar comandos más complejos o ambiguos.
                voiceEngine.speak(
                    reply(languageTag, "Todavía no sé hacer eso, pero lo puedo aprender.", "I don't know how to do that yet, but I can learn it."),
                    languageTag
                )
            }
        }
    }

    // ---------- ACCIONES REALES ----------

    private fun openAppByName(appName: String, lang: String) {
        val apps = pm.getInstalledApplications(android.content.pm.PackageManager.GET_META_DATA)
        val match = apps.firstOrNull {
            pm.getApplicationLabel(it).toString().contains(appName, ignoreCase = true)
        }
        if (match != null) {
            val launchIntent = pm.getLaunchIntentForPackage(match.packageName)
            launchIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            voiceEngine.speak(reply(lang, "Abriendo $appName", "Opening $appName"), lang)
        } else {
            voiceEngine.speak(reply(lang, "No encontré la app $appName", "I couldn't find $appName"), lang)
        }
    }

    private fun callContact(name: String, lang: String) {
        // Requiere permiso CALL_PHONE concedido en runtime.
        // En una versión completa, aquí se consulta el ContentResolver de Contactos
        // para resolver "name" a un número de teléfono real.
        voiceEngine.speak(
            reply(lang, "Función de llamada lista, falta conectar el número de $name", "Call feature ready, need to connect $name's number"),
            lang
        )
        // Ejemplo de cómo se dispara la llamada una vez tengas el número:
        // val callIntent = Intent(Intent.ACTION_CALL).apply { data = Uri.parse("tel:$phoneNumber") }
        // context.startActivity(callIntent)
    }

    private fun searchWeb(query: String, lang: String) {
        val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(android.app.SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        voiceEngine.speak(reply(lang, "Buscando $query", "Searching for $query"), lang)
    }

    private fun takePhoto(lang: String) {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        voiceEngine.speak(reply(lang, "Abriendo cámara", "Opening camera"), lang)
    }

    private fun tellTime(lang: String) {
        val now = DateFormat.format("HH:mm", Date()).toString()
        voiceEngine.speak(reply(lang, "Son las $now", "It's $now"), lang)
    }

    private fun readNotifications(lang: String) {
        val notifications: List<StatusBarNotification> = CharlieNotificationListener.activeNotifications
        if (notifications.isEmpty()) {
            voiceEngine.speak(reply(lang, "No tienes notificaciones nuevas", "You have no new notifications"), lang)
            return
        }
        val summary = notifications.joinToString(". ") {
            val title = it.notification.extras.getString("android.title") ?: ""
            val textBody = it.notification.extras.getString("android.text") ?: ""
            "$title: $textBody"
        }
        voiceEngine.speak(summary, lang)
    }

    // ---------- HELPERS ----------

    private fun extractAppName(text: String): String {
        return text.substringAfter("abre").substringAfter("abrir").substringAfter("open").trim()
    }

    private fun extractAfterKeyword(text: String, keywords: List<String>): String {
        var result = text
        for (k in keywords) {
            if (result.lowercase().contains(k)) {
                result = result.lowercase().substringAfter(k).trim()
                break
            }
        }
        return result
    }

    private fun reply(lang: String, es: String, en: String): String {
        return if (lang.startsWith("es")) es else en
    }
}
