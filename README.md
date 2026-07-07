# CHARLIE — Android nativo

Reconstrucción 100% nativa (Kotlin + Jetpack Compose, MVVM, minSdk 26) del prototipo web
`index-2.html`. Sin WebView para lógica: todo usa Intents, SpeechRecognizer/TextToSpeech,
ContactsContract, MediaStore y APIs nativas del sistema.

## Cómo compilar

1. Abrí la carpeta `Charlie/` con Android Studio (Koala o más nuevo).
2. Dejá que Gradle sincronice (usa AGP 8.5.0 / Kotlin 1.9.24 / compileSdk 34).
   - Si Android Studio pide regenerar el `gradle-wrapper.jar`, aceptá — este proyecto
     se armó sin acceso a red, así que el wrapper trae solo `gradle-wrapper.properties`;
     Android Studio lo completa automáticamente al abrir el proyecto (o corré
     `gradle wrapper --gradle-version 8.7` una vez si preferís hacerlo a mano).
3. `Run ▶` sobre un dispositivo/emulador con Google Play Services (para reconocimiento
   de voz, Google Fonts descargables y deep links de Play Store).

## API keys necesarias

- **Gemini**: gratuita en https://aistudio.google.com/apikey. Se pega en el campo de
  la app (input tipo password) y se guarda cifrada con `EncryptedSharedPreferences`
  (Android Keystore) — nunca en texto plano.
- **Imágenes**: se mantiene **Openverse** (misma API pública gratuita sin clave que
  usaba el prototipo web) en `ImageSearchApi.kt`. Si preferís Unsplash o Google Custom
  Search Image API, solo hace falta:
  1. Crear una interfaz Retrofit nueva con la misma forma de retorno que `ImageSearchApi`.
  2. Agregar la clave a `SecureKeyStore`.
  3. Apuntar `ImageRepository` a la nueva interfaz.

## Estructura de paquetes

```
com.charlie.assistant
├── ui/            (theme, components: ParticleSphere, CharlieToast, ImageGalleryModal, MainScreen)
├── viewmodel/      (CharlieViewModel: StateFlow único, orquesta todo)
├── commands/       (CommandParser, Command.kt, AppSearchProvider + impls, AppLauncher,
│                    MessagingHelper, CallHelper, FileGeneratorHelper)
├── network/        (Retrofit: GeminiApi, ImageSearchApi, NetworkModule)
└── data/           (SecureKeyStore, ContactsRepository, ImageRepository, VoiceManager)
```

## Fuentes (Orbitron / Share Tech Mono)

Se usan como **Google Fonts descargables** (`androidx.compose.ui.text.font.googlefonts`),
que requieren Google Play Services en el dispositivo. Si vas a distribuir la app fuera
de Play / en dispositivos sin GMS, es más confiable **bundlear los .ttf** directamente:
descargalos de fonts.google.com, ponelos en `res/font/`, y cambiá `Theme.kt` para usar
`Font(R.font.orbitron_bold)` en vez del `GoogleFont.Provider`. El array de certificados
en `res/values/font_certs.xml` es el estándar público de Android para el proveedor de
Google Fonts — si tu build falla al validarlo, es la señal de que conviene bundlear
los archivos en vez de depender del proveedor.

## Limitaciones de deep links por dispositivo/versión

- **Instagram/Pinterest**: los esquemas `instagram://` y `pinterest://` no son una API
  pública documentada y estable; Meta/Pinterest pueden cambiarlos sin aviso. El fallback
  siempre es la versión web (`AppSearchProvider` ya lo maneja).
- **Play Store (`market://`)**: si el dispositivo no tiene Play Store instalado (algunos
  Android sin GMS, ROMs alternativas), `AppLauncher` cae automáticamente a la versión web.
- **Android 11+ (`queries` en el Manifest)**: cualquier paquete nuevo que agregues al mapa
  de `AppLauncher`/`AppSearchProvider` necesita también su `<package android:name="..."/>`
  en el `<queries>` del Manifest, o `getLaunchIntentForPackage`/`getPackageInfo` van a
  devolver null aunque la app esté instalada.
- **WhatsApp**: por política de la propia app (no del sistema), el usuario siempre debe
  tocar "Enviar" manualmente — igual que en el prototipo web, esto no es evitable siendo
  nativo tampoco.

## Permisos y cuándo se piden

Todos se piden en tiempo de ejecución, justo antes de la acción que los necesita (nunca
todos juntos al abrir la app), con un mensaje de motivo (`PermisoPendiente.motivo`) que
podés mostrar en un diálogo antes de disparar el picker del sistema.

| Permiso | Se pide al... |
|---|---|
| `RECORD_AUDIO` | tocar el micrófono por primera vez |
| `READ_CONTACTS` | pedir WhatsApp/SMS/llamada a un nombre (no a un número) |
| `WRITE_CONTACTS` | pedir "guardar contacto" |
| `CALL_PHONE` | pedir "llamá a X" (si se niega, cae a `ACTION_DIAL`) |
| — | `SEND_SMS` está declarado pero `ACTION_SENDTO` con `smsto:` no lo requiere en runtime; se deja declarado por si se cambia a `SmsManager.sendTextMessage` directo |

## Generación de archivos

- **TXT**: escritura directa.
- **PDF**: `android.graphics.pdf.PdfDocument` (sin dependencias externas), con salto de
  página automático cuando el texto no entra.
- **DOCX**: `Apache POI (poi-ooxml)`, genera un `.docx` real y abrible en Word/Google Docs.
- Los tres se guardan con `MediaStore.Downloads` (scoped storage, Android 10+) en la
  carpeta pública **Descargas**, sin pedir `WRITE_EXTERNAL_STORAGE` salvo en API ≤ 28.

## Nota sobre el ícono de la app

El ícono incluido es un vector simple (círculo cian sobre fondo negro) para que el
proyecto compile sin assets externos. Reemplazalo por tu propio ícono en
`res/mipmap-anydpi-v26/` cuando tengas el diseño final.
