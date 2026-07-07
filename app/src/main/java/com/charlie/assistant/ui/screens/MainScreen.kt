package com.charlie.assistant.ui.screens

import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.charlie.assistant.ui.components.CharlieToast
import com.charlie.assistant.ui.components.ImageGalleryModal
import com.charlie.assistant.ui.components.ParticleSphere
import com.charlie.assistant.ui.theme.*
import com.charlie.assistant.viewmodel.CharlieUiState
import com.charlie.assistant.viewmodel.CoreState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MainScreen(
    state: CharlieUiState,
    onInputChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onSend: () -> Unit,
    onSaveKey: () -> Unit,
    onMicPressed: () -> Unit,
    onToastDismiss: () -> Unit,
    onGalleryClose: () -> Unit,
    onImageClick: (com.charlie.assistant.data.ImagenResultado) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            TopBarClock()

            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ParticleSphere(
                        modifier = Modifier.size(270.dp),
                        state = state.coreState
                    )
                    Text(
                        text = state.statusText,
                        color = if (state.coreState == CoreState.LISTENING) AmberListen else CyanCore,
                        fontSize = 11.sp,
                        letterSpacing = 3.sp,
                        fontFamily = OrbitronFamily,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    AnimatedBars(active = state.coreState == CoreState.LISTENING || state.coreState == CoreState.SPEAKING)
                }
            }

            // Campo de clave API (se mantiene visible; si ya está guardada, no molesta mucho verlo igual)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                var showKeyField by remember { mutableStateOf(!state.apiReady) }
                if (showKeyField) {
                    OutlinedTextField(
                        value = state.apiKeyInput,
                        onValueChange = onApiKeyChange,
                        placeholder = { Text("Pega aquí tu clave de Gemini...", fontSize = 12.sp) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = ShareTechMonoFamily, fontSize = 13.sp),
                        colors = charlieFieldColors()
                    )
                    RoundIconButton(icon = Icons.Filled.Save, contentDescription = "Guardar clave") {
                        onSaveKey(); showKeyField = false
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RoundIconButton(
                    icon = Icons.Filled.Mic,
                    contentDescription = "Hablar",
                    highlighted = state.coreState == CoreState.LISTENING,
                    onClick = onMicPressed
                )
                OutlinedTextField(
                    value = state.inputText,
                    onValueChange = onInputChange,
                    placeholder = { Text("Escribe un comando...", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.weight(1f),
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = ShareTechMonoFamily, fontSize = 13.sp),
                    colors = charlieFieldColors()
                )
                RoundIconButton(icon = Icons.Filled.Send, contentDescription = "Enviar", onClick = onSend)
            }

            Text(
                text = "CONSIGUE TU CLAVE GRATIS EN AISTUDIO.GOOGLE.COM/APIKEY",
                color = CyanDim,
                fontSize = 9.sp,
                letterSpacing = 1.5.sp,
                fontFamily = ShareTechMonoFamily,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }

        Box(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 90.dp)) {
            CharlieToast(message = state.toastMessage, onDismiss = onToastDismiss)
        }

        if (state.imageGalleryQuery != null) {
            ImageGalleryModal(
                query = state.imageGalleryQuery,
                loading = state.imageGalleryLoading,
                items = state.imageGalleryItems,
                statusMessage = state.imageGalleryStatus,
                onClose = onGalleryClose,
                onImageClick = onImageClick
            )
        }
    }
}

@Composable
private fun TopBarClock() {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            kotlinx.coroutines.delay(1000)
        }
    }
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Column {
            Text("C H A R L I E", color = CyanCore, fontFamily = OrbitronFamily, fontSize = 15.sp, letterSpacing = 4.sp)
            Text("Sistema de asistencia", color = CyanDim, fontSize = 9.sp, fontFamily = ShareTechMonoFamily)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(SimpleDateFormat("HH:mm:ss", Locale("es")).format(now), color = CyanCore, fontSize = 14.sp, fontFamily = ShareTechMonoFamily)
            Text(SimpleDateFormat("dd MMM yyyy", Locale("es")).format(now).uppercase(), color = CyanDim, fontSize = 9.sp, fontFamily = ShareTechMonoFamily)
        }
    }
}

@Composable
private fun AnimatedBars(active: Boolean) {
    val infinite = rememberInfiniteTransition(label = "bars")
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(top = 8.dp).height(16.dp)) {
        repeat(7) { i ->
            val heightFraction by infinite.animateFloat(
                initialValue = 0.2f, targetValue = if (active) 1f else 0.2f,
                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                    androidx.compose.animation.core.tween(600, delayMillis = i * 60, easing = androidx.compose.animation.core.LinearEasing),
                    androidx.compose.animation.core.RepeatMode.Reverse
                ), label = "bar$i"
            )
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight(if (active) heightFraction else 0.2f)
                    .background(CyanCore.copy(alpha = if (active) 1f else 0.3f), RoundedCornerShape(1.dp))
                    .align(Alignment.Bottom)
            )
        }
    }
}

@Composable
private fun RoundIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .background(if (highlighted) AmberListen else Color(0x144FE1FF), CircleShape)
            .border(1.dp, if (highlighted) AmberListen else CyanCore, CircleShape)
    ) {
        Icon(icon, contentDescription = contentDescription, tint = if (highlighted) Color.Black else CyanCore)
    }
}

@Composable
private fun charlieFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CyanCore,
    unfocusedBorderColor = CyanDim,
    focusedTextColor = TextLight,
    unfocusedTextColor = TextLight,
    cursorColor = CyanCore,
    focusedContainerColor = Color(0xCC060D12),
    unfocusedContainerColor = Color(0xCC060D12)
)
