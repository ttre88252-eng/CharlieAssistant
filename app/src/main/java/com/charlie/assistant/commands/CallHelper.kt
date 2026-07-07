package com.charlie.assistant.commands

import android.content.Context
import android.content.Intent
import android.net.Uri

object CallHelper {
    /** Requiere permiso CALL_PHONE ya concedido; el caller (ViewModel) valida eso antes. */
    fun llamarDirecto(context: Context, numero: String) {
        val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$numero"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /** Fallback si no hay permiso CALL_PHONE: abre el marcador con el número, el usuario confirma. */
    fun abrirMarcador(context: Context, numero: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$numero"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
