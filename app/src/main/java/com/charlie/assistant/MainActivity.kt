package com.charlie.assistant

import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.charlie.assistant.ui.screens.MainScreen
import com.charlie.assistant.ui.theme.CharlieTheme
import com.charlie.assistant.viewmodel.CharlieViewModel

class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> pendingPermissionCallback?.invoke(granted); pendingPermissionCallback = null }

    private var pendingPermissionCallback: ((Boolean) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CharlieTheme {
                val viewModel: CharlieViewModel = viewModel()
                val state by viewModel.uiState.collectAsState()

                // Dispara cualquier Intent que el ViewModel haya preparado (deep links, marcador, agenda).
                LaunchedEffect(state.pendingIntent) {
                    state.pendingIntent?.let {
                        try { startActivity(it) } catch (e: Exception) { /* app de destino ausente; ya se avisó por voz/toast */ }
                        viewModel.limpiarIntentPendiente()
                    }
                }

                // Maneja la solicitud de permisos en tiempo de ejecución pedida por el ViewModel.
                LaunchedEffect(state.permisoPendiente) {
                    val pendiente = state.permisoPendiente ?: return@LaunchedEffect
                    val yaConcedido = ContextCompat.checkSelfPermission(this@MainActivity, pendiente.permiso) == PackageManager.PERMISSION_GRANTED
                    viewModel.limpiarPermisoPendiente()
                    if (yaConcedido) {
                        pendiente.onResultado(true)
                    } else {
                        pendingPermissionCallback = pendiente.onResultado
                        requestPermissionLauncher.launch(pendiente.permiso)
                    }
                }

                MainScreen(
                    state = state,
                    onInputChange = viewModel::onInputChange,
                    onApiKeyChange = viewModel::onApiKeyInputChange,
                    onSend = viewModel::enviarTexto,
                    onSaveKey = viewModel::guardarApiKey,
                    onMicPressed = {
                        val granted = ContextCompat.checkSelfPermission(
                            this@MainActivity, android.Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        viewModel.onMicPressed(granted)
                    },
                    onToastDismiss = viewModel::limpiarToast,
                    onGalleryClose = viewModel::cerrarGaleria,
                    onImageClick = { item ->
                        startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(item.landingUrl)))
                    }
                )
            }
        }
    }
}
