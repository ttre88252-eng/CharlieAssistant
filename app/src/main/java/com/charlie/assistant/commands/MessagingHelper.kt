package com.charlie.assistant.commands

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri

sealed class MensajeResultado {
    data class Enviado(val canal: String) : MensajeResultado()
    object AppNoInstalada : MensajeResultado()
}

object MessagingHelper {

    private fun whatsappInstalado(context: Context): Boolean = try {
        context.packageManager.getPackageInfo("com.whatsapp", 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    /**
     * Abre WhatsApp con el mensaje precargado hacia [numero]. Igual que en la web, el usuario
     * final debe tocar "enviar" dentro de WhatsApp — eso es una restricción de la propia app,
     * no del navegador, así que se mantiene igual siendo nativo.
     */
    fun enviarWhatsapp(context: Context, numero: String, mensaje: String): MensajeResultado {
        val numeroLimpio = numero.replace(Regex("[^\\d+]"), "").removePrefix("+")
        if (!whatsappInstalado(context)) return MensajeResultado.AppNoInstalada
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$numeroLimpio?text=${Uri.encode(mensaje)}"))
            .setPackage("com.whatsapp")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return MensajeResultado.Enviado("WhatsApp")
    }

    /** SMS nativo vía smsto:, usado explícitamente o como fallback si no hay WhatsApp. */
    fun enviarSms(context: Context, numero: String, mensaje: String): MensajeResultado {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$numero")).apply {
            putExtra("sms_body", mensaje)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return MensajeResultado.Enviado("SMS")
    }
}
