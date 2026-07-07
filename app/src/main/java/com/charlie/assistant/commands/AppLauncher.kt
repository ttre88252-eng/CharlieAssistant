package com.charlie.assistant.commands

import android.content.Context
import android.content.Intent
import android.net.Uri

enum class LaunchResult { OPENED_APP, OPENED_PLAY_STORE, OPENED_WEB }

object AppLauncher {

    // Mapa nombre hablado -> paquete Android conocido (equivalente nativo del APPS_WEB del prototipo).
    private val PACKAGE_MAP = mapOf(
        "instagram" to "com.instagram.android",
        "facebook" to "com.facebook.katana",
        "messenger" to "com.facebook.orca",
        "telegram" to "org.telegram.messenger",
        "tiktok" to "com.zhiliaoapp.musically",
        "spotify" to "com.spotify.music",
        "maps" to "com.google.android.apps.maps",
        "mapas" to "com.google.android.apps.maps",
        "gmail" to "com.google.android.gm",
        "correo" to "com.google.android.gm",
        "twitter" to "com.twitter.android",
        "x" to "com.twitter.android",
        "netflix" to "com.netflix.mediaclient",
        "drive" to "com.google.android.apps.docs",
        "pinterest" to "com.pinterest",
        "youtube" to "com.google.android.youtube",
        "whatsapp" to "com.whatsapp"
    )

    // URL web equivalente, usada como último recurso si ni la app ni Play Store están disponibles.
    private val WEB_MAP = mapOf(
        "instagram" to "https://www.instagram.com",
        "facebook" to "https://www.facebook.com",
        "messenger" to "https://www.messenger.com",
        "telegram" to "https://web.telegram.org",
        "tiktok" to "https://www.tiktok.com",
        "spotify" to "https://open.spotify.com",
        "maps" to "https://www.google.com/maps",
        "mapas" to "https://www.google.com/maps",
        "gmail" to "https://mail.google.com",
        "correo" to "https://mail.google.com",
        "twitter" to "https://x.com",
        "x" to "https://x.com",
        "netflix" to "https://www.netflix.com",
        "drive" to "https://drive.google.com",
        "pinterest" to "https://www.pinterest.com",
        "youtube" to "https://www.youtube.com"
    )

    fun abrir(context: Context, nombreHablado: String): LaunchResult {
        val clave = quitarAcentos(nombreHablado.lowercase()).trim()
        val pkg = PACKAGE_MAP[clave]

        if (pkg != null) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                return LaunchResult.OPENED_APP
            }
            // No instalada: ofrecemos su ficha en Play Store.
            return try {
                val marketIntent = Intent(
                    Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(marketIntent)
                LaunchResult.OPENED_PLAY_STORE
            } catch (e: Exception) {
                abrirWeb(context, clave, nombreHablado)
                LaunchResult.OPENED_WEB
            }
        }

        abrirWeb(context, clave, nombreHablado)
        return LaunchResult.OPENED_WEB
    }

    private fun abrirWeb(context: Context, clave: String, nombreOriginal: String) {
        val url = WEB_MAP[clave] ?: "https://www.google.com/search?q=${Uri.encode(nombreOriginal)}&btnI=1"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
