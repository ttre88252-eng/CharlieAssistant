package com.charlie.assistant

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Este servicio es lo que le da a Charlie "ojos y manos" dentro de otras apps:
 * - Leer qué hay en pantalla (accesibilidad del árbol de vistas)
 * - Tocar botones, escribir texto, hacer scroll
 * - Detectar cambios de pantalla en tiempo real
 *
 * El usuario debe activarlo manualmente en:
 * Ajustes > Accesibilidad > Apps descargadas > Charlie > Activar
 * (Android no permite activarlo por código por razones de seguridad)
 */
class CharlieAccessibilityService : AccessibilityService() {

    companion object {
        // Referencia estática para que otras clases (como CommandDispatcher)
        // puedan pedirle acciones a este servicio una vez esté activo.
        var instance: CharlieAccessibilityService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Log.d("Charlie", "Servicio de accesibilidad conectado")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Aquí Charlie puede reaccionar a cambios de pantalla en tiempo real,
        // por ejemplo detectar cuándo se abrió un teclado, una app, un diálogo, etc.
    }

    override fun onInterrupt() {
        Log.d("Charlie", "Servicio de accesibilidad interrumpido")
    }

    /** Simula un toque en una coordenada específica de la pantalla. */
    fun tap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()
        dispatchGesture(gesture, null, null)
    }

    /** Busca un nodo en pantalla por su texto visible y lo toca. */
    fun tapByText(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val node = findNodeByText(root, text)
        return if (node != null) {
            node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            true
        } else {
            false
        }
    }

    private fun findNodeByText(node: AccessibilityNodeInfo, text: String): AccessibilityNodeInfo? {
        if (node.text?.toString()?.contains(text, ignoreCase = true) == true) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findNodeByText(child, text)
            if (found != null) return found
        }
        return null
    }

    /** Devuelve un resumen en texto de lo que hay en pantalla (para que Charlie "vea"). */
    fun describeScreen(): String {
        val root = rootInActiveWindow ?: return "No puedo ver la pantalla ahora mismo"
        val builder = StringBuilder()
        collectText(root, builder)
        return builder.toString().ifBlank { "La pantalla no tiene texto visible" }
    }

    private fun collectText(node: AccessibilityNodeInfo, builder: StringBuilder) {
        node.text?.let { if (it.isNotBlank()) builder.append(it).append(". ") }
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { collectText(it, builder) }
        }
    }
}
