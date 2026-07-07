package com.charlie.assistant.commands

import android.content.ContentValues
import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import org.apache.poi.xwpf.usermodel.XWPFDocument
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class GuardadoResultado {
    data class Ok(val nombreArchivo: String) : GuardadoResultado()
    data class Error(val motivo: String) : GuardadoResultado()
}

/**
 * Genera TXT / PDF / DOCX reales y los guarda en la carpeta pública "Descargas" usando
 * MediaStore.Downloads (scoped storage, sin pedir WRITE_EXTERNAL_STORAGE en Android 10+).
 */
object FileGeneratorHelper {

    fun generarYGuardar(context: Context, tipo: TipoArchivo, contenido: String, tituloSugerido: String?): GuardadoResultado {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale("es")).format(Date())
        val baseName = (tituloSugerido?.take(40)?.trim()?.replace(Regex("[^A-Za-z0-9_\\-ÁÉÍÓÚÑáéíóúñ ]"), "")
            ?.replace(" ", "_")?.ifBlank { null }) ?: "CHARLIE_$timestamp"

        return try {
            when (tipo) {
                TipoArchivo.TXT -> guardarBytes(context, "$baseName.txt", "text/plain", contenido.toByteArray())
                TipoArchivo.PDF -> guardarBytes(context, "$baseName.pdf", "application/pdf", generarPdf(baseName, contenido))
                TipoArchivo.DOCX -> guardarBytes(
                    context, "$baseName.docx",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    generarDocx(baseName, contenido)
                )
            }
        } catch (e: Exception) {
            GuardadoResultado.Error(e.message ?: "error desconocido")
        }
    }

    private fun generarPdf(titulo: String, cuerpo: String): ByteArray {
        val document = PdfDocument()
        val pageWidth = 595 // A4 @ 72dpi aprox
        val pageHeight = 842
        val margin = 40f

        val titlePaint = Paint().apply { textSize = 18f; isFakeBoldText = true }
        val datePaint = Paint().apply { textSize = 10f; color = 0xFF666666.toInt() }
        val bodyPaint = Paint().apply { textSize = 12f }

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = margin + 20f

        canvas.drawText(titulo, margin, y, titlePaint)
        y += 20f
        val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es")).format(Date())
        canvas.drawText("Generado por CHARLIE — $fecha", margin, y, datePaint)
        y += 30f

        val maxWidth = pageWidth - margin * 2
        for (paragraph in cuerpo.split("\n")) {
            val words = paragraph.split(" ")
            var line = StringBuilder()
            for (word in words) {
                val tentative = if (line.isEmpty()) word else "$line $word"
                if (bodyPaint.measureText(tentative) > maxWidth) {
                    y = drawLineWithPageBreak(document, page, canvas, line.toString(), margin, y, bodyPaint, pageWidth, pageHeight) { newPage, newCanvas ->
                        page = newPage; canvas = newCanvas
                    }
                    line = StringBuilder(word)
                } else {
                    line = StringBuilder(tentative)
                }
            }
            y = drawLineWithPageBreak(document, page, canvas, line.toString(), margin, y, bodyPaint, pageWidth, pageHeight) { newPage, newCanvas ->
                page = newPage; canvas = newCanvas
            }
            y += 6f
        }

        document.finishPage(page)
        val out = java.io.ByteArrayOutputStream()
        document.writeTo(out)
        document.close()
        return out.toByteArray()
    }

    private fun drawLineWithPageBreak(
        document: PdfDocument,
        currentPage: PdfDocument.Page,
        currentCanvas: android.graphics.Canvas,
        text: String,
        margin: Float,
        yIn: Float,
        paint: Paint,
        pageWidth: Int,
        pageHeight: Int,
        onNewPage: (PdfDocument.Page, android.graphics.Canvas) -> Unit
    ): Float {
        var y = yIn
        var canvas = currentCanvas
        var page = currentPage
        if (y > pageHeight - margin) {
            document.finishPage(page)
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create())
            canvas = page.canvas
            y = margin + 20f
            onNewPage(page, canvas)
        }
        canvas.drawText(text, margin, y, paint)
        return y + 16f
    }

    private fun generarDocx(titulo: String, cuerpo: String): ByteArray {
        val doc = XWPFDocument()
        val titleParagraph = doc.createParagraph()
        val titleRun = titleParagraph.createRun()
        titleRun.setText(titulo)
        titleRun.isBold = true
        titleRun.fontSize = 16

        val dateParagraph = doc.createParagraph()
        val dateRun = dateParagraph.createRun()
        dateRun.setText("Generado por CHARLIE — " + SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es")).format(Date()))
        dateRun.fontSize = 9
        dateRun.isItalic = true

        doc.createParagraph() // espacio en blanco

        for (paragraph in cuerpo.split("\n")) {
            val p = doc.createParagraph()
            val run = p.createRun()
            run.setText(paragraph)
            run.fontSize = 11
        }

        val out = java.io.ByteArrayOutputStream()
        doc.write(out)
        doc.close()
        return out.toByteArray()
    }

    private fun guardarBytes(context: Context, fileName: String, mimeType: String, bytes: ByteArray): GuardadoResultado {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return GuardadoResultado.Error("no se pudo crear el archivo en Descargas")
            resolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: return GuardadoResultado.Error("no se pudo abrir el archivo para escritura")
        } else {
            // Fallback legacy (API < 29): requiere WRITE_EXTERNAL_STORAGE, declarado con maxSdkVersion=28.
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val file = File(downloadsDir, fileName)
            FileOutputStream(file).use { it.write(bytes) }
        }
        return GuardadoResultado.Ok(fileName)
    }
}
