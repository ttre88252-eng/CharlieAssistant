package com.charlie.assistant.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.charlie.assistant.commands.*
import com.charlie.assistant.data.*
import com.charlie.assistant.network.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class CoreState { IDLE, LISTENING, SPEAKING, THINKING }

data class ChatMessage(val role: String, val content: String) // role: "user" | "model"

data class PermisoPendiente(val permiso: String, val motivo: String, val onResultado: (Boolean) -> Unit)

data class CharlieUiState(
    val coreState: CoreState = CoreState.IDLE,
    val statusText: String = "INICIANDO...",
    val apiReady: Boolean = false,
    val apiKeyInput: String = "",
    val inputText: String = "",
    val toastMessage: String? = null,
    val history: List<ChatMessage> = emptyList(),
    val imageGalleryQuery: String? = null,
    val imageGalleryLoading: Boolean = false,
    val imageGalleryItems: List<ImagenResultado> = emptyList(),
    val imageGalleryStatus: String? = null,
    val pendingIntent: Intent? = null, // el ViewModel no puede iniciar Activities directamente
    val permisoPendiente: PermisoPendiente? = null
)

private const val SYSTEM_PROMPT = "Eres CHARLIE, un asistente de IA con personalidad tipo mayordomo británico " +
    "estilo J.A.R.V.I.S. de Iron Man: formal, ingenioso, leal, ligeramente sarcástico pero siempre servicial. " +
    "Te diriges al usuario como 'señor' o 'jefe' ocasionalmente. Respondes en español, de forma CONCISA " +
    "(máximo 2-3 frases salvo que pidan detalle), ya que tus respuestas se leen en voz alta. Tienes acceso a " +
    "búsqueda en internet en tiempo real: cuando la pregunta dependa de información actual, hazlo y RESUME lo " +
    "que encuentres en 2-3 frases claras, sin inventar. También puedes abrir apps, buscar dentro de ellas, " +
    "enviar WhatsApp/SMS, llamar por teléfono, generar archivos PDF/Word/TXT y buscar imágenes."

class CharlieViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CharlieUiState())
    val uiState: StateFlow<CharlieUiState> = _uiState.asStateFlow()

    private val keyStore = SecureKeyStore(application)
    private val contactsRepository = ContactsRepository(application)
    private val imageRepository = ImageRepository()
    private var lastAssistantReply: String? = null

    private var voiceManager: VoiceManager? = null

    init {
        val savedKey = keyStore.getGeminiKey()
        if (!savedKey.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(apiReady = true, statusText = "SISTEMA LISTO")
        } else {
            _uiState.value = _uiState.value.copy(statusText = "SISTEMA LISTO") // input de texto sigue disponible sin clave
        }
        voiceManager = VoiceManager(application) { event -> onVoiceEvent(event) }
        voiceManager?.init()
    }

    // ---------- Entrada de texto / clave API ----------

    fun onInputChange(text: String) { _uiState.value = _uiState.value.copy(inputText = text) }
    fun onApiKeyInputChange(text: String) { _uiState.value = _uiState.value.copy(apiKeyInput = text) }

    fun guardarApiKey() {
        val key = _uiState.value.apiKeyInput.trim()
        if (key.isBlank()) return
        keyStore.saveGeminiKey(key)
        _uiState.value = _uiState.value.copy(apiReady = true, apiKeyInput = "")
        addAssistantMessage("Clave guardada. Ya puedes hablarme, jefe.", speak = false)
    }

    fun enviarTexto() {
        val text = _uiState.value.inputText.trim()
        if (text.isBlank()) return
        _uiState.value = _uiState.value.copy(inputText = "")
        procesar(text)
    }

    // ---------- Micrófono ----------

    fun onMicPressed(permisoConcedido: Boolean) {
        if (_uiState.value.coreState == CoreState.LISTENING) {
            voiceManager?.detenerEscucha()
            return
        }
        if (!permisoConcedido) {
            _uiState.value = _uiState.value.copy(
                permisoPendiente = PermisoPendiente(
                    android.Manifest.permission.RECORD_AUDIO,
                    "CHARLIE necesita el micrófono para escucharte."
                ) { granted -> if (granted) voiceManager?.escuchar() else mostrarToast("⚠️ Permiso de micrófono denegado.") }
            )
            return
        }
        voiceManager?.escuchar()
    }

    fun limpiarPermisoPendiente() { _uiState.value = _uiState.value.copy(permisoPendiente = null) }
    fun limpiarIntentPendiente() { _uiState.value = _uiState.value.copy(pendingIntent = null) }
    fun limpiarToast() { _uiState.value = _uiState.value.copy(toastMessage = null) }
    fun cerrarGaleria() {
        _uiState.value = _uiState.value.copy(imageGalleryQuery = null, imageGalleryItems = emptyList())
    }

    private fun onVoiceEvent(event: VoiceEvent) {
        when (event) {
            is VoiceEvent.ListeningStarted -> setCoreState(CoreState.LISTENING, "ESCUCHANDO...")
            is VoiceEvent.ListeningEnded -> if (_uiState.value.coreState == CoreState.LISTENING) setCoreState(CoreState.IDLE, "SISTEMA LISTO")
            is VoiceEvent.Result -> procesar(event.text)
            is VoiceEvent.Error -> {
                setCoreState(CoreState.IDLE, "SISTEMA LISTO")
                mostrarToast("⚠️ " + event.message)
            }
            is VoiceEvent.SpeakingStarted -> setCoreState(CoreState.SPEAKING, "RESPONDIENDO...")
            is VoiceEvent.SpeakingEnded -> if (_uiState.value.coreState == CoreState.SPEAKING) setCoreState(CoreState.IDLE, "SISTEMA LISTO")
        }
    }

    private fun setCoreState(state: CoreState, text: String) {
        _uiState.value = _uiState.value.copy(coreState = state, statusText = text)
    }

    private fun mostrarToast(msg: String) { _uiState.value = _uiState.value.copy(toastMessage = msg) }

    // ---------- Orquestación principal (equivalente a askVeritas) ----------

    private fun procesar(userText: String) {
        addUserMessage(userText)
        val cmd = CommandParser.detectar(userText)
        if (cmd != null) {
            ejecutarComando(cmd)
            return
        }
        if (!_uiState.value.apiReady) {
            addAssistantMessage("Todavía no tengo tu clave de Gemini. Pégala arriba y presioná Guardar.", speak = false)
            return
        }
        consultarGemini(userText)
    }

    private fun consultarGemini(userText: String) {
        setCoreState(CoreState.THINKING, "PROCESANDO...")
        val key = keyStore.getGeminiKey() ?: return
        viewModelScope.launch {
            try {
                val contents = _uiState.value.history.map {
                    GeminiContent(role = if (it.role == "model") "model" else "user", parts = listOf(GeminiPart(it.content)))
                }
                val response = NetworkModule.geminiApi.generateContent(
                    apiKey = key,
                    request = GeminiRequest(
                        systemInstruction = GeminiSystemInstruction(listOf(GeminiPart(SYSTEM_PROMPT))),
                        contents = contents
                    )
                )
                val body = response.body()
                val reply = body?.candidates?.firstOrNull()?.content?.parts
                    ?.mapNotNull { it.text }?.joinToString(" ")?.trim()
                    ?: body?.error?.message
                    ?: "Disculpe, no obtuve respuesta."
                addAssistantMessage(reply, speak = true)
            } catch (e: Exception) {
                setCoreState(CoreState.IDLE, "SISTEMA LISTO")
                addAssistantMessage("Hubo un fallo de conexión con Gemini, jefe.", speak = true)
            }
        }
    }

    private fun addUserMessage(text: String) {
        _uiState.value = _uiState.value.copy(history = _uiState.value.history + ChatMessage("user", text))
    }

    private fun addAssistantMessage(text: String, speak: Boolean) {
        lastAssistantReply = text
        _uiState.value = _uiState.value.copy(history = _uiState.value.history + ChatMessage("model", text))
        if (speak) voiceManager?.hablar(text) else setCoreState(CoreState.IDLE, "SISTEMA LISTO")
    }

    // ---------- Ejecución de comandos locales ----------

    private fun ejecutarComando(cmd: Command) {
        when (cmd) {
            is Command.YoutubeOpen -> lanzarUrl("Abriendo YouTube, jefe.", "youtube")
            is Command.BuscarEnApp -> ejecutarBusquedaEnApp(cmd)
            is Command.AppOpen -> ejecutarAppOpen(cmd)
            is Command.ContactoGuardar -> ejecutarContactoGuardar(cmd)
            is Command.Whatsapp -> ejecutarWhatsapp(cmd)
            is Command.Sms -> ejecutarSms(cmd)
            is Command.Llamar -> ejecutarLlamada(cmd)
            is Command.ImageSearch -> ejecutarBusquedaImagenes(cmd)
            is Command.GenerarArchivo -> ejecutarGenerarArchivo(cmd)
        }
    }

    private fun lanzarUrl(mensaje: String, appKey: String) {
        addAssistantMessage(mensaje, speak = true)
        val provider = AppSearchRegistry.get(appKey)
        if (provider != null) {
            val launch = provider.buildSearchLaunch(getApplication(), "")
            _uiState.value = _uiState.value.copy(pendingIntent = launch.intent)
        }
    }

    private fun ejecutarBusquedaEnApp(cmd: Command.BuscarEnApp) {
        val provider = AppSearchRegistry.get(cmd.app)
        if (provider == null) {
            addAssistantMessage("No tengo integrada la búsqueda en ${cmd.app}, jefe.", speak = true)
            return
        }
        val launch = provider.buildSearchLaunch(getApplication(), cmd.query)
        val mensaje = if (launch.usedFallback)
            "No tenés ${provider.appLabel} instalado, señor, te muestro la búsqueda en el navegador."
        else
            "Buscando \"${cmd.query}\" en ${provider.appLabel}, señor."
        addAssistantMessage(mensaje, speak = true)
        _uiState.value = _uiState.value.copy(pendingIntent = launch.intent)
    }

    private fun ejecutarAppOpen(cmd: Command.AppOpen) {
        val nombreLindo = cmd.nombre.replaceFirstChar { it.uppercase() }
        addAssistantMessage("Abriendo $nombreLindo, jefe.", speak = true)
        // El propio AppLauncher llama a startActivity porque no necesita volver al Composable.
        AppLauncher.abrir(getApplication(), cmd.nombre)
    }

    private fun ejecutarContactoGuardar(cmd: Command.ContactoGuardar) {
        _uiState.value = _uiState.value.copy(
            permisoPendiente = PermisoPendiente(
                android.Manifest.permission.WRITE_CONTACTS,
                "CHARLIE necesita acceso a tus contactos para guardar este número."
            ) { granted ->
                if (granted) {
                    val ok = contactsRepository.guardarContacto(cmd.nombre, cmd.numero)
                    if (ok) addAssistantMessage("Listo, guardé a ${cmd.nombre} con el número ${cmd.numero}, jefe.", speak = true)
                    else addAssistantMessage("No pude guardar el contacto, jefe. Probemos desde la agenda directamente.", speak = true)
                } else {
                    _uiState.value = _uiState.value.copy(pendingIntent = contactsRepository.intentInsertarContacto(cmd.nombre, cmd.numero))
                }
            }
        )
    }

    private fun resolverNumero(destinatario: String): String? {
        if (pareceNumero(destinatario)) return normalizarNumero(destinatario)
        val encontrados = contactsRepository.buscarPorNombre(destinatario)
        return when {
            encontrados.isEmpty() -> null
            encontrados.size == 1 -> encontrados.first().numero
            else -> null // ambiguo: se pide aclaración en el caller
        }
    }

    private fun ejecutarWhatsapp(cmd: Command.Whatsapp) {
        _uiState.value = _uiState.value.copy(
            permisoPendiente = PermisoPendiente(
                android.Manifest.permission.READ_CONTACTS, "CHARLIE necesita ver tus contactos para encontrar a ${cmd.destinatario}."
            ) { _ ->
                val encontrados = if (pareceNumero(cmd.destinatario)) emptyList() else contactsRepository.buscarPorNombre(cmd.destinatario)
                val numero = if (pareceNumero(cmd.destinatario)) normalizarNumero(cmd.destinatario) else encontrados.firstOrNull()?.numero

                when {
                    numero != null && encontrados.size <= 1 -> {
                        val resultado = MessagingHelper.enviarWhatsapp(getApplication(), numero, cmd.mensaje)
                        when (resultado) {
                            is MensajeResultado.Enviado -> addAssistantMessage(
                                "Abriendo WhatsApp para ${cmd.destinatario} con el mensaje listo. Solo falta que toques enviar, jefe.", speak = true
                            )
                            MensajeResultado.AppNoInstalada -> {
                                addAssistantMessage("No tenés WhatsApp instalado, jefe. Te lo mando por SMS.", speak = true)
                                MessagingHelper.enviarSms(getApplication(), numero, cmd.mensaje)
                            }
                        }
                    }
                    encontrados.size > 1 -> addAssistantMessage(
                        "Encontré varios contactos como ${cmd.destinatario}, jefe. Decime el nombre completo o el número directamente.", speak = true
                    )
                    else -> addAssistantMessage(
                        "No tengo el número de ${cmd.destinatario} guardado, jefe. Decime \"guarda el contacto de ${cmd.destinatario} con el número...\" primero.",
                        speak = true
                    )
                }
            }
        )
    }

    private fun ejecutarSms(cmd: Command.Sms) {
        _uiState.value = _uiState.value.copy(
            permisoPendiente = PermisoPendiente(
                android.Manifest.permission.READ_CONTACTS, "CHARLIE necesita ver tus contactos para encontrar a ${cmd.destinatario}."
            ) { _ ->
                val numero = resolverNumero(cmd.destinatario)
                if (numero == null) {
                    addAssistantMessage("No encontré el número de ${cmd.destinatario}, jefe.", speak = true)
                } else {
                    MessagingHelper.enviarSms(getApplication(), numero, cmd.mensaje)
                    addAssistantMessage("Abriendo el SMS para ${cmd.destinatario}, jefe.", speak = true)
                }
            }
        )
    }

    private fun ejecutarLlamada(cmd: Command.Llamar) {
        _uiState.value = _uiState.value.copy(
            permisoPendiente = PermisoPendiente(
                android.Manifest.permission.READ_CONTACTS, "CHARLIE necesita ver tus contactos para llamar a ${cmd.destinatario}."
            ) { _ ->
                val encontrados = contactsRepository.buscarPorNombre(cmd.destinatario)
                when {
                    encontrados.size == 1 -> {
                        val numero = encontrados.first().numero
                        _uiState.value = _uiState.value.copy(
                            permisoPendiente = PermisoPendiente(
                                android.Manifest.permission.CALL_PHONE, "CHARLIE necesita permiso para llamar directamente."
                            ) { callGranted ->
                                addAssistantMessage("Llamando a ${cmd.destinatario}, jefe.", speak = true)
                                if (callGranted) CallHelper.llamarDirecto(getApplication(), numero)
                                else _uiState.value = _uiState.value.copy(
                                    pendingIntent = Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:$numero"))
                                )
                            }
                        )
                    }
                    encontrados.size > 1 -> addAssistantMessage(
                        "Encontré varios contactos como ${cmd.destinatario}, jefe. ¿Cuál es el apellido?", speak = true
                    )
                    else -> addAssistantMessage("No encontré a ${cmd.destinatario} en tu agenda, jefe.", speak = true)
                }
            }
        )
    }

    private fun ejecutarBusquedaImagenes(cmd: Command.ImageSearch) {
        if (cmd.origen == "pinterest") {
            addAssistantMessage("Buscando imágenes de ${cmd.query} en Pinterest, señor.", speak = true)
            val launch = PinterestSearchProvider.buildSearchLaunch(getApplication(), cmd.query)
            _uiState.value = _uiState.value.copy(pendingIntent = launch.intent)
            return
        }
        addAssistantMessage("Buscando imágenes de ${cmd.query}, señor.", speak = true)
        _uiState.value = _uiState.value.copy(
            imageGalleryQuery = cmd.query, imageGalleryLoading = true, imageGalleryItems = emptyList(), imageGalleryStatus = "BUSCANDO..."
        )
        viewModelScope.launch {
            when (val resultado = imageRepository.buscar(cmd.query)) {
                is ImagenBusquedaResultado.Ok -> _uiState.value = _uiState.value.copy(
                    imageGalleryLoading = false, imageGalleryItems = resultado.items, imageGalleryStatus = null
                )
                is ImagenBusquedaResultado.SinResultados -> _uiState.value = _uiState.value.copy(
                    imageGalleryLoading = false, imageGalleryStatus = "No encontré imágenes para \"${cmd.query}\", jefe."
                )
                is ImagenBusquedaResultado.Error -> _uiState.value = _uiState.value.copy(
                    imageGalleryLoading = false, imageGalleryStatus = "Hubo un fallo buscando imágenes, jefe."
                )
            }
        }
    }

    private fun ejecutarGenerarArchivo(cmd: Command.GenerarArchivo) {
        val contenido = cmd.contenido.ifBlank { lastAssistantReply ?: "" }
        if (contenido.isBlank()) {
            addAssistantMessage("¿Qué contenido querés que ponga en el archivo, jefe?", speak = true)
            return
        }
        val resultado = FileGeneratorHelper.generarYGuardar(getApplication(), cmd.tipo, contenido, cmd.titulo)
        when (resultado) {
            is GuardadoResultado.Ok -> addAssistantMessage(
                "Listo, guardé ${resultado.nombreArchivo} en tu carpeta de Descargas, jefe.", speak = true
            )
            is GuardadoResultado.Error -> addAssistantMessage(
                "No pude generar el archivo, jefe: ${resultado.motivo}.", speak = true
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager?.liberar()
    }
}
