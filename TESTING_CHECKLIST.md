# Checklist de pruebas manuales — CHARLIE Android

## 0. Arranque
- [ ] La app abre directo al HUD (esfera + reloj), sin pantallas intermedias.
- [ ] El reloj/fecha se actualiza cada segundo.
- [ ] Sin clave de Gemini guardada: el campo de clave aparece; escribir en el input de
      texto y enviar un comando local (ej. "abrí YouTube") funciona igual sin la clave.

## 1. Núcleo Gemini
- [ ] Pegar una clave válida y tocar Guardar → aparece "Clave guardada..." y el campo desaparece.
- [ ] Preguntar algo genérico ("¿qué día es hoy?") → responde en texto + voz.
- [ ] Preguntar algo que requiera búsqueda actual (ej. "¿quién ganó el partido de anoche?")
      → responde con resumen breve.
- [ ] Clave inválida → mensaje de error legible, sin crash.
- [ ] Sin internet → "Hubo un fallo de conexión con Gemini, jefe."

## 2. Voz
- [ ] Primer toque al micrófono → diálogo de permiso RECORD_AUDIO.
- [ ] Permiso denegado → toast con instrucciones, sin crash.
- [ ] Permiso concedido → esfera pasa a ámbar, estado "ESCUCHANDO...".
- [ ] Hablar un comando → se transcribe y procesa igual que si se escribiera.
- [ ] Respuesta hablada → esfera celeste, estado "RESPONDIENDO...", vuelve a reposo al terminar.
- [ ] Dispositivo sin reconocimiento de voz disponible → toast explicando usar el texto.

## 3. Abrir apps instaladas
- [ ] "Abrí Instagram" con Instagram instalado → abre la app directamente.
- [ ] "Abrí Instagram" sin Instagram instalado → abre su ficha en Play Store.
- [ ] "Abrí [app desconocida]" → cae a búsqueda web ("voy a tener suerte").
- [ ] Sin Play Store en el dispositivo → cae directo a la web, sin crash.

## 4. Búsqueda dentro de apps
- [ ] "Buscá rock en Spotify" con Spotify instalado → abre resultados de búsqueda dentro de Spotify.
- [ ] "Buscá rock en Spotify" sin Spotify → abre open.spotify.com/search en el navegador,
      y CHARLIE avisa por voz "no tenés Spotify instalado...".
- [ ] Repetir para YouTube, Instagram, Pinterest, Google.

## 5. Mensajería
- [ ] "Mandale un whatsapp a Juan diciendo hola" con Juan guardado en la agenda y
      WhatsApp instalado → abre WhatsApp con el mensaje precargado.
- [ ] Mismo comando sin WhatsApp instalado → cae a SMS automáticamente.
- [ ] Nombre ambiguo (dos "Juan" en la agenda) → CHARLIE pide aclaración, no manda nada.
- [ ] "Guardá el contacto de Ana con el número +54911..." → aparece realmente en la
      agenda del teléfono (verificar en la app Contactos).
- [ ] Sin permiso WRITE_CONTACTS → cae a `ACTION_INSERT` prellenado.

## 6. Llamadas
- [ ] "Llamá a Pedro" con un solo número guardado y permiso CALL_PHONE concedido →
      inicia la llamada directamente.
- [ ] Mismo comando sin permiso CALL_PHONE → abre el marcador con el número, sin llamar solo.
- [ ] Contacto con varios números o no encontrado → CHARLIE pide aclaración, no inventa número.

## 7. Generación de archivos
- [ ] "Creame un TXT con..." → aparece el .txt real en Descargas (verificar con un
      explorador de archivos o `adb shell ls /sdcard/Download`).
- [ ] "Pasame esto a PDF" → el .pdf abre correctamente en un lector de PDF, con título y fecha.
- [ ] "Guardalo en Word" → el .docx abre correctamente en Word/Google Docs (no es un .txt renombrado).
- [ ] Texto largo → el PDF pagina correctamente (salto de página automático).
- [ ] CHARLIE confirma por voz y en pantalla el nombre del archivo guardado.

## 8. Imágenes
- [ ] "Mostrame fotos de gatos" → abre la galería nativa (grid), carga miniaturas.
- [ ] Sin resultados → mensaje "No encontré imágenes para...".
- [ ] Sin conexión → mensaje de fallo, sin crash.
- [ ] "Buscá en Pinterest fotos de decoración" → abre Pinterest (o su web) en vez de la galería nativa.
- [ ] Tocar una miniatura → abre la imagen en el navegador / vista de detalle.

## 9. Interfaz
- [ ] Colores/tipografías coinciden con el prototipo (cian reposo, ámbar escuchando, celeste hablando).
- [ ] El toast de error tiene el estilo propio (fondo oscuro, borde rojo), no el Toast nativo de Android.
- [ ] Rotar el dispositivo no rompe el layout (o queda bloqueado en portrait, según se configure).

## 10. Permisos denegados en cascada
- [ ] Denegar TODOS los permisos opcionales uno por uno y verificar que cada función
      cae a su fallback (web, SMS, ACTION_DIAL, ACTION_INSERT) sin crashear la app.
