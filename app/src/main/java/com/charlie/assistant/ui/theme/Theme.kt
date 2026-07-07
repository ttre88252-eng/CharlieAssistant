package com.charlie.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.text.googlefonts.Font as GFont
import com.charlie.assistant.R

// ---- Paleta exacta del prototipo HTML ----
val BgDeep = Color(0xFF030608)
val PanelDark = Color(0xFF060D12)
val CyanCore = Color(0xFF4FE1FF)
val CyanDim = Color(0xFF1C6B82)
val AmberListen = Color(0xFFFFB340)
val RedError = Color(0xFFFF3D3D)
val TextLight = Color(0xFFCDEEFF)
val SkyBlueSpeak = Color(0xFF87CEFA)
val GridLine = Color(0x124FE1FF)

private val provider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

// Orbitron for titles/status, Share Tech Mono for body/monospace HUD text.
// If Google Play services fonts are unavailable on a device, Compose falls back to the
// system default automatically — CHARLIE never crashes because of a missing font.
val OrbitronFamily = FontFamily(
    GFont(googleFont = GoogleFont("Orbitron"), fontProvider = provider, weight = FontWeight.Normal),
    GFont(googleFont = GoogleFont("Orbitron"), fontProvider = provider, weight = FontWeight.SemiBold),
    GFont(googleFont = GoogleFont("Orbitron"), fontProvider = provider, weight = FontWeight.ExtraBold)
)

val ShareTechMonoFamily = FontFamily(
    GFont(googleFont = GoogleFont("Share Tech Mono"), fontProvider = provider, weight = FontWeight.Normal)
)

private val CharlieColorScheme = darkColorScheme(
    background = BgDeep,
    surface = PanelDark,
    primary = CyanCore,
    secondary = AmberListen,
    error = RedError,
    onBackground = TextLight,
    onSurface = TextLight
)

@Composable
fun CharlieTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CharlieColorScheme,
        typography = MaterialTheme.typography,
        content = content
    )
}
