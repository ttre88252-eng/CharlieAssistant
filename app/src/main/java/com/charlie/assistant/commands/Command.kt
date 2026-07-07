package com.charlie.assistant.commands

sealed class Command {
    data class YoutubeOpen(val nothing: Unit = Unit) : Command()
    data class BuscarEnApp(val app: String, val query: String) : Command()
    data class AppOpen(val nombre: String) : Command()
    data class ContactoGuardar(val nombre: String, val numero: String) : Command()
    data class Whatsapp(val destinatario: String, val mensaje: String) : Command()
    data class Sms(val destinatario: String, val mensaje: String) : Command()
    data class Llamar(val destinatario: String) : Command()
    data class ImageSearch(val query: String, val origen: String? = null) : Command()
    data class GenerarArchivo(val tipo: TipoArchivo, val contenido: String, val titulo: String?) : Command()
}

enum class TipoArchivo { TXT, PDF, DOCX }
