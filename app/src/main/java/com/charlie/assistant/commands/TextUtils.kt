package com.charlie.assistant.commands

import java.text.Normalizer

/** "mándale" -> "mandale": evita que un acento presente/ausente rompa las regex. */
fun quitarAcentos(s: String): String {
    val normalized = Normalizer.normalize(s, Normalizer.Form.NFD)
    return normalized.replace(Regex("\\p{Mn}+"), "")
}

fun normalizarNumero(raw: String): String {
    val s = raw.trim()
    val conMas = s.startsWith("+")
    val digits = s.filter { it.isDigit() }
    return if (conMas) "+$digits" else digits
}

fun pareceNumero(s: String): Boolean {
    return Regex("^[+\\d][\\d\\s\\-()]{5,}$").matches(s.trim())
}
