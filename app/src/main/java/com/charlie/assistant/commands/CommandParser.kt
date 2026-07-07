package com.charlie.assistant.commands

/**
 * Detecta comandos locales SIN pasar por la IA, igual que `detectarComandoLocal` en el
 * prototipo web. Devuelve null si el texto no matchea ningún patrón conocido (en ese caso
 * el ViewModel lo manda a Gemini).
 */
object CommandParser {

    private val APPS_CON_BUSQUEDA = setOf("youtube", "spotify", "instagram", "pinterest", "google")

    private val reVerboEnvio = Regex(
        "\\b(?:mand[ae](?:le|selo|selos)?\\w*|mandar\\w*|env[ií]a(?:le|selo)?\\w*|enviar\\w*|" +
            "escrib[ií](?:le|elo)?\\w*|escribir\\w*|avis[ae](?:le|selo)?\\w*|avisar\\w*|dile|dale|" +
            "decile|decir\\w*|pasale|pasar\\w*|notific[ae]le\\w*|notificar\\w*|comunic[ae]le\\w*|comunicar\\w*)\\b",
        RegexOption.IGNORE_CASE
    )
    private val reWhatsapp = Regex("whats\\s*app|wasap", RegexOption.IGNORE_CASE)
    private val reSms = Regex("\\bsms\\b|mensaje\\s+de\\s+texto", RegexOption.IGNORE_CASE)
    private val reLlamar = Regex("\\b(?:llam[ae](?:le)?\\w*|llamar\\w*|marc[ae](?:le)?\\w*)\\b", RegexOption.IGNORE_CASE)

    fun detectar(textoOriginal: String): Command? {
        val t = textoOriginal.trim()
        val low = quitarAcentos(t.lowercase())

        detectarArchivo(t, low)?.let { return it }
        detectarLlamada(t, low)?.let { return it }
        detectarContactoGuardar(t, low)?.let { return it }
        detectarBusquedaEnApp(t, low)?.let { return it }
        detectarYoutube(t, low)?.let { return it }
        detectarMensaje(t, low)?.let { return it }
        detectarImagenes(t, low)?.let { return it }
        detectarAppOpen(t, low)?.let { return it }
        return null
    }

    // "creame un pdf con...", "pasame esto a word", "guardalo en un txt titulado ..."
    private fun detectarArchivo(t: String, low: String): Command? {
        if (!Regex("\\b(pdf|word|docx|txt|documento|archivo)\\b").containsMatchIn(low)) return null
        val esCreacion = Regex("\\b(cream\\w*|creal?\\w*|genera\\w*|arma\\w*|hac[ée]\\w*|guarda\\w*|pasa\\w*|exporta\\w*|descarga\\w*)\\b")
            .containsMatchIn(low)
        if (!esCreacion) return null

        val tipo = when {
            Regex("\\bdocx\\b|\\bword\\b").containsMatchIn(low) -> TipoArchivo.DOCX
            Regex("\\bpdf\\b").containsMatchIn(low) -> TipoArchivo.PDF
            Regex("\\btxt\\b|texto\\s+plano").containsMatchIn(low) -> TipoArchivo.TXT
            else -> TipoArchivo.TXT
        }

        // Contenido: todo lo que sigue a "con" / "que diga" / ":" ; si no hay marcador,
        // se usa el texto completo y el ViewModel decide si usar el último mensaje de CHARLIE.
        val marcadores = listOf(
            Regex("con\\s+el\\s+siguiente\\s+contenido\\s*:?\\s*", RegexOption.IGNORE_CASE),
            Regex("que\\s+diga\\s*:?\\s*", RegexOption.IGNORE_CASE),
            Regex("\\bcon\\s*:?\\s*", RegexOption.IGNORE_CASE),
            Regex(":\\s*")
        )
        var contenido: String? = null
        for (m in marcadores) {
            val match = m.find(t)
            if (match != null && match.range.last < t.length - 1) {
                contenido = t.substring(match.range.last + 1).trim()
                break
            }
        }
        return Command.GenerarArchivo(tipo, contenido ?: "", titulo = null)
    }

    // "llamá a Juan", "marcale a Pedro"
    private fun detectarLlamada(t: String, low: String): Command? {
        if (!reLlamar.containsMatchIn(low)) return null
        if (reWhatsapp.containsMatchIn(low)) return null // evita colisión con "llamalo por whatsapp"
        val limpio = t.replace(reLlamar, " ").replace(Regex("\\s{2,}"), " ").trim()
        val m = Regex("\\b(?:a|con)\\s+([A-Za-zÀ-ÿ][A-Za-zÀ-ÿ]*(?:\\s+[A-Za-zÀ-ÿ]+)?)", RegexOption.IGNORE_CASE)
            .find(limpio) ?: return null
        return Command.Llamar(m.groupValues[1].trim())
    }

    // "guarda el contacto de Juan con el numero 5491122334455"
    private fun detectarContactoGuardar(t: String, low: String): Command? {
        val m = Regex(
            "(?:guard\\w*|agreg\\w*|anot\\w*)\\s+(?:el\\s+)?contacto\\s+(?:de\\s+)?(.+?)\\s+(?:con\\s+el\\s+)?numero\\s+([+\\d][\\d\\s\\-()]+)",
            RegexOption.IGNORE_CASE
        ).find(low) ?: return null
        // Recapturamos del texto original para no perder mayúsculas del nombre.
        val nombreLow = m.groupValues[1].trim()
        val numero = normalizarNumero(m.groupValues[2])
        val nombreOriginal = t.substring(
            minOf(m.groups[1]!!.range.first, t.length),
            minOf(m.groups[1]!!.range.last + 1, t.length)
        ).ifBlank { nombreLow }
        return Command.ContactoGuardar(nombreOriginal, numero)
    }

    // "buscá algo de rock en spotify", "buscame gatos en pinterest", "busca recetas en google"
    private fun detectarBusquedaEnApp(t: String, low: String): Command? {
        val appMatch = APPS_CON_BUSQUEDA.firstOrNull { app ->
            Regex("\\ben\\s+$app\\b", RegexOption.IGNORE_CASE).containsMatchIn(low)
        } ?: return null
        val esBusqueda = Regex("\\bbusca\\w*|encontr\\w*|mostr\\w*\\b", RegexOption.IGNORE_CASE).containsMatchIn(low)
        if (!esBusqueda) return null

        val sinVerbo = t.replace(Regex("\\bbusca\\w*|encontr\\w*|mostr\\w*", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\ben\\s+$appMatch\\b", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s{2,}"), " ").trim()
        val query = sinVerbo.ifBlank { return null }
        return Command.BuscarEnApp(appMatch, query)
    }

    private fun detectarYoutube(t: String, low: String): Command? {
        if (!low.contains("youtube")) return null
        val esBusqueda = Regex("\\bbusca\\w*|encontr\\w*|pon\\w*|reproduc\\w*\\b", RegexOption.IGNORE_CASE).containsMatchIn(low)
        if (!esBusqueda) return Command.YoutubeOpen()
        val query = t.replace(Regex("\\byoutube\\b|\\bbusca\\w*|\\ben\\b", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s{2,}"), " ").trim()
        return if (query.isBlank()) Command.YoutubeOpen() else Command.BuscarEnApp("youtube", query)
    }

    // WhatsApp / SMS: mismo algoritmo flexible del prototipo (verbo de envío + canal),
    // extrayendo mensaje por comillas, marcador textual, o heurística de "a <nombre> <resto>".
    private fun detectarMensaje(t: String, low: String): Command? {
        val esWhatsapp = reWhatsapp.containsMatchIn(low)
        val esSms = !esWhatsapp && reSms.containsMatchIn(low)
        if (!esWhatsapp && !esSms) return null
        if (!reVerboEnvio.containsMatchIn(low)) return null

        var resto = t
        var mensaje: String? = null

        val mq = Regex("[\"“”]([^\"“”]+)[\"“”]").find(resto)
        if (mq != null) {
            mensaje = mq.groupValues[1].trim()
            resto = resto.removeRange(mq.range)
        } else {
            val marcadores = listOf(
                Regex("dici[eé]ndo(?:le)?\\s+que\\s*:?\\s*", RegexOption.IGNORE_CASE),
                Regex("dici[eé]ndo(?:le)?\\s*:?\\s*", RegexOption.IGNORE_CASE),
                Regex("que\\s+le\\s+dig(?:a|as)\\s*:?\\s*", RegexOption.IGNORE_CASE),
                Regex("que\\s+dig(?:a|as)\\s*:?\\s*", RegexOption.IGNORE_CASE),
                Regex("con\\s+el\\s+mensaje\\s*:?\\s*", RegexOption.IGNORE_CASE),
                Regex("mensaje\\s*:\\s*", RegexOption.IGNORE_CASE),
                Regex(":\\s*")
            )
            for (marcador in marcadores) {
                val mm = marcador.find(resto)
                if (mm != null && mm.range.last < resto.length - 1) {
                    mensaje = resto.substring(mm.range.last + 1).trim()
                    resto = resto.substring(0, mm.range.first)
                    break
                }
            }
            if (mensaje == null) {
                val limpioBase = t.replace(Regex("whats\\s*app|wasap|\\bsms\\b", RegexOption.IGNORE_CASE), " ")
                    .replace(reVerboEnvio, " ")
                    .replace(Regex("\\s{2,}"), " ").trim()
                val am = Regex(
                    "\\b(?:a|para)\\s+([A-Za-zÀ-ÿ0-9+][A-Za-zÀ-ÿ]*(?:\\s+[A-Za-zÀ-ÿ]+)?)\\s+(.+)$",
                    RegexOption.IGNORE_CASE
                ).find(limpioBase)
                if (am != null) {
                    return build(esWhatsapp, am.groupValues[1].trim(), am.groupValues[2].trim())
                }
            }
        }

        val destinatarioMatch = Regex("\\b(?:a|para)\\s+([A-Za-zÀ-ÿ0-9+][A-Za-zÀ-ÿ]*(?:\\s+[A-Za-zÀ-ÿ]+)?)", RegexOption.IGNORE_CASE)
            .find(resto) ?: return null
        val destinatario = destinatarioMatch.groupValues[1].trim()
        return build(esWhatsapp, destinatario, mensaje ?: "")
    }

    private fun build(esWhatsapp: Boolean, destinatario: String, mensaje: String): Command =
        if (esWhatsapp) Command.Whatsapp(destinatario, mensaje) else Command.Sms(destinatario, mensaje)

    private fun detectarImagenes(t: String, low: String): Command? {
        val esPedidoImagen = Regex("\\bimagen(?:es)?\\b|\\bfotos?\\b", RegexOption.IGNORE_CASE).containsMatchIn(low)
        if (!esPedidoImagen) return null
        val origen = if (low.contains("pinterest")) "pinterest" else null
        var s = quitarAcentos(t)
        s = s.replace(
            Regex(
                "\\b(?:por\\s+favor|podrias|puedes|podes|quisiera|quiero|necesito|me\\s+puedes?|me\\s+podrias?|" +
                    "muestra(?:me)?|ensena(?:me)?|busca(?:me)?|dame|traeme|encuentrame|pasame|mandame|ver|en|pinterest|una|unas|unos)\\b",
                RegexOption.IGNORE_CASE
            ), " "
        )
        s = s.replace(Regex("\\b(?:imagen(?:es)?|fotos?)\\b", RegexOption.IGNORE_CASE), " ")
        s = s.replace(Regex("\\s{2,}"), " ").trim()
        s = s.replace(Regex("^(?:de|del|de\\s+la|de\\s+los|de\\s+las)\\s+", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+(?:de|del)\\s*$", RegexOption.IGNORE_CASE), "").trim()
        if (s.isBlank()) return null
        return Command.ImageSearch(s, origen)
    }

    // Fallback genérico: "abrí Instagram", "entrá a Netflix", "andá a Spotify"
    private fun detectarAppOpen(t: String, low: String): Command? {
        val m = Regex(
            "\\b(?:abr[ií]\\w*|entr[áa]\\w*|and[áa]\\w*|met[ée]te\\w*|ve\\s+a|ir\\s+a)\\b\\s+(?:a\\s+)?(.+)$",
            RegexOption.IGNORE_CASE
        ).find(t) ?: return null
        val nombre = m.groupValues[1].trim().trimEnd('.', '!', '?')
        if (nombre.isBlank()) return null
        return Command.AppOpen(nombre)
    }
}
