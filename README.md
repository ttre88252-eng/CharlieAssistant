# Charlie — Asistente estilo Jarvis para Android

## Qué incluye este esqueleto (ya funcional)
- ✅ Estructura completa de proyecto Android Studio (Kotlin)
- ✅ Permisos configurados en el Manifest
- ✅ `VoiceEngine`: reconocimiento de voz (multi-idioma) y respuesta hablada
- ✅ `CommandDispatcher`: ejecuta comandos reales — abrir apps, buscar en internet,
  tomar foto, decir la hora, leer notificaciones
- ✅ `CharlieAccessibilityService`: ve y controla la pantalla de otras apps
- ✅ `CharlieNotificationListener`: lee notificaciones activas
- ✅ `CharlieForegroundService`: mantiene a Charlie escuchando en segundo plano
- ✅ `PorcupineWakeWordListener`: estructura para el wake word "Hey DC"
- ✅ `MainActivity`: pantalla para conceder todos los permisos paso a paso

## Cómo abrirlo en tu celular
1. Instala **Android Studio** en tu computadora (no se puede compilar APKs desde el celular directamente).
2. Abre esta carpeta (`CharlieAssistant`) como proyecto en Android Studio.
3. Conecta tu celular por USB con "Depuración USB" activada, o usa un emulador.
4. Dale "Run" ▶️. Se instalará la app en tu celular.
5. Abre la app y sigue los 5 botones en orden para dar permisos.

## Pendiente por configurar (pasos manuales tuyos)
1. **Wake word "Hey DC"**: crea cuenta gratis en https://console.picovoice.ai,
   entrena la palabra clave, descarga el archivo `.ppn`, ponlo en
   `app/src/main/assets/hey_dc_android.ppn`, y pega tu AccessKey en
   `CharlieForegroundService.kt`.
2. **Llamadas por nombre de contacto**: falta conectar `ContentResolver` de
   Contactos para resolver "Juan" → número real (te puedo dar ese código cuando lo pidas).
3. **Publicar en redes sociales**: cada red requiere su propia app de desarrollador
   y OAuth (Meta for Developers, X API, TikTok for Developers). La forma más simple
   y que funciona ya mismo es usar `Intent.ACTION_SEND` para compartir contenido
   a la app que el usuario elija.
4. **Conectar el LLM (el "cerebro" real de Charlie)**: ahora mismo `CommandDispatcher`
   usa reglas simples (if/contains). El siguiente paso es mandar el texto transcrito
   a la API de Claude con "tool use" para que decida la intención con lenguaje
   natural real en cualquier idioma, en vez de buscar palabras clave.

## Próximos pasos sugeridos (dime cuál quieres primero)
- [ ] Conectar el LLM real como cerebro de decisión (reemplaza las reglas if/contains)
- [ ] Resolver contactos reales para llamadas y mensajes
- [ ] Reproducción de música (Spotify/YouTube Music vía Intents)
- [ ] Compartir/publicar contenido a redes sociales
- [ ] Captura y lectura de pantalla en tiempo real (MediaProjection)
- [ ] Subida de archivos e imágenes a la nube
