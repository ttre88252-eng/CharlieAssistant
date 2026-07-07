package com.charlie.assistant.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.charlie.assistant.viewmodel.CoreState
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class SpherePoint(val theta: Float, val phi: Float)

@Composable
fun ParticleSphere(modifier: Modifier = Modifier, state: CoreState) {
    val density = 90
    val points = remember {
        List(density) {
            val theta = kotlin.math.acos((2f * Random.nextFloat() - 1f).toDouble()).toFloat()
            val phi = 2f * Math.PI.toFloat() * Random.nextFloat()
            SpherePoint(theta, phi)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "sphereRotation")
    // Ciclo continuo (0..1) usado para derivar tanto el ángulo de rotación como el pulso,
    // igual que `Date.now()*0.005` + requestAnimationFrame en el original.
    val cycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(1_000_000, easing = LinearEasing), RepeatMode.Restart),
        label = "cycle"
    )

    val active = state == CoreState.LISTENING || state == CoreState.SPEAKING
    val (cr, cg, cb) = when (state) {
        CoreState.LISTENING -> Triple(255, 179, 64)   // ámbar
        CoreState.SPEAKING -> Triple(135, 206, 250)   // celeste
        else -> Triple(0, 191, 255)                    // cian (idle / thinking)
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val radius: Float = minOf(w, h) * 0.33f
        val time: Float = cycle * 5f
        val pulseFactor: Float = if (active) 1f else 0f
        val pulse: Float = 1f + 0.15f * pulseFactor * sin(time * 2f).toFloat()
        val angleY: Float = cycle * 1.3f * 0.05f
        val angleX: Float = cycle * 0.05f

        points.forEach { p ->
            var x: Float = radius * sin(p.theta.toDouble()).toFloat() * cos(p.phi.toDouble()).toFloat() * pulse
            var y: Float = radius * sin(p.theta.toDouble()).toFloat() * sin(p.phi.toDouble()).toFloat() * pulse
            var z: Float = radius * cos(p.theta.toDouble()).toFloat() * pulse

            val tempX: Float = x * cos(angleY.toDouble()).toFloat() - z * sin(angleY.toDouble()).toFloat()
            val tempZ: Float = x * sin(angleY.toDouble()).toFloat() + z * cos(angleY.toDouble()).toFloat()
            x = tempX; z = tempZ

            val tempY: Float = y * cos(angleX.toDouble()).toFloat() - z * sin(angleX.toDouble()).toFloat()
            val tempZ2: Float = y * sin(angleX.toDouble()).toFloat() + z * cos(angleX.toDouble()).toFloat()
            y = tempY; z = tempZ2

            val scale: Float = 300f / (300f + z)
            val screenX: Float = w / 2f + x * scale
            val screenY: Float = h / 2f + y * scale

            val pointSize: Float = 2f + (radius + z) / 60f
            val opacity: Float = (0.3f + (z + radius) / (2f * radius)).coerceIn(0f, 1f)
            val brightness: Int = if (active) 255 else (180 + 30 * cos((time + z).toDouble())).toInt().coerceIn(0, 255)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(brightness, brightness, brightness, (opacity * 255).toInt()),
                        Color(cr, cg, cb, (opacity * 0.6f * 255).toInt()),
                        Color(cr, cg, cb, 0)
                    ),
                    center = Offset(screenX, screenY),
                    radius = pointSize * 3f
                ),
                radius = pointSize,
                center = Offset(screenX, screenY)
            )
        }
    }
}
