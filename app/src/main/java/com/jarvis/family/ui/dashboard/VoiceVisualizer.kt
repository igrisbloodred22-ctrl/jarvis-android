package com.jarvis.family.ui.dashboard

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jarvis.family.domain.model.AssistantId
import com.jarvis.family.domain.model.AssistantStatus
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Original JARVIS-inspired animated voice visualizer. JARVIS uses concentric orbital
 * rings and symmetric bars; FRIDAY uses an angular radial arc lattice.
 */
@Composable
fun VoiceVisualizer(
    assistant: AssistantId,
    status: AssistantStatus,
    accent: Color,
    reducedMotion: Boolean = false,
    size: Dp = 240.dp
) {
    val infinite = rememberInfiniteTransition(label = "jarvis_visualizer")
    val phase by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (reducedMotion) 12_000 else 4_000, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (reducedMotion) 4_000 else 1_200, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val activity = when (status) {
        AssistantStatus.LISTENING -> 1.0f
        AssistantStatus.SPEAKING -> 0.85f
        AssistantStatus.PROCESSING -> 0.55f
        AssistantStatus.ONLINE -> 0.22f
        AssistantStatus.OFFLINE -> 0.05f
    }
    val motion = if (reducedMotion) 0.15f else 1f

    Canvas(Modifier.size(size)) {
        val cx = size.toPx() / 2f
        val cy = size.toPx() / 2f
        val baseRadius = size.toPx() * 0.34f
        val animatedRadius = baseRadius + pulse * 6f * activity * motion

        // Soft multi-layer holographic glow
        for (layer in 3 downTo 1) {
            drawCircle(
                color = accent.copy(alpha = 0.04f * layer * (0.5f + activity)),
                radius = animatedRadius + layer * 11f,
                style = Stroke(width = (layer * 4f).dp.toPx())
            )
        }

        if (assistant == AssistantId.JARVIS) {
            // Concentric orbital rings with segment accents
            drawCircle(accent.copy(alpha = 0.55f), radius = animatedRadius, style = Stroke(width = 2.dp.toPx()))
            drawCircle(accent.copy(alpha = 0.28f), radius = animatedRadius * 0.76f, style = Stroke(width = 1.2.dp.toPx()))
            drawArc(
                color = accent.copy(alpha = 0.9f),
                startAngle = phase * 360f * motion,
                sweepAngle = 70f + 50f * activity,
                useCenter = false,
                style = Stroke(width = 3.dp.toPx())
            )
            drawArc(
                color = Color.White.copy(alpha = 0.45f),
                startAngle = 180f + phase * 240f * motion,
                sweepAngle = 40f,
                useCenter = false,
                style = Stroke(width = 1.5.dp.toPx())
            )
            // 48 symmetric radial waveform bars
            val bars = 48
            for (i in 0 until bars) {
                val angle = (i.toFloat() / bars) * 2f * PI.toFloat()
                val wave = (sin(angle * 6f + phase * 6f * motion) + 1f) * 0.5f
                val barLength = (5f + 22f * activity * wave) * (if (i % 4 == 0) 1.15f else 0.8f)
                val start = Offset(cx + cos(angle) * (animatedRadius + 6f), cy + sin(angle) * (animatedRadius + 6f))
                val end = Offset(cx + cos(angle) * (animatedRadius + 6f + barLength), cy + sin(angle) * (animatedRadius + 6f + barLength))
                drawLine(accent.copy(alpha = 0.35f + 0.55f * wave * activity), start, end, strokeWidth = 2.dp.toPx())
            }
            drawCircle(accent.copy(alpha = 0.16f + 0.18f * pulse * activity), radius = animatedRadius * 0.5f)
            drawCircle(accent.copy(alpha = 0.85f), radius = 5.dp.toPx())
        } else {
            // FRIDAY: angular hexagonal lattice + sweeping arcs
            val sides = 6
            for (ring in 0..2) {
                val r = animatedRadius * (0.65f + ring * 0.22f)
                for (i in 0 until sides) {
                    val a1 = (i.toFloat() / sides) * 2f * PI.toFloat() + phase * 0.3f * motion
                    val a2 = ((i + 1).toFloat() / sides) * 2f * PI.toFloat() + phase * 0.3f * motion
                    drawLine(
                        accent.copy(alpha = 0.25f + 0.35f * activity),
                        Offset(cx + cos(a1) * r, cy + sin(a1) * r),
                        Offset(cx + cos(a2) * r, cy + sin(a2) * r),
                        strokeWidth = (if (ring == 2) 1.8f else 1f).dp.toPx()
                    )
                }
            }
            for (i in 0 until 36) {
                val angle = (i.toFloat() / 36f) * 2f * PI.toFloat()
                val wave = (sin(angle * 9f - phase * 7f * motion) + 1f) * 0.5f
                val len = 4f + 26f * activity * wave * (if (i % 3 == 0) 1.2f else 0.7f)
                drawLine(
                    accent.copy(alpha = 0.3f + 0.6f * wave),
                    Offset(cx + cos(angle) * (animatedRadius + 3f), cy + sin(angle) * (animatedRadius + 3f)),
                    Offset(cx + cos(angle) * (animatedRadius + 3f + len), cy + sin(angle) * (animatedRadius + 3f + len)),
                    strokeWidth = 1.6.dp.toPx()
                )
            }
            drawArc(
                accent.copy(alpha = 0.85f),
                startAngle = -phase * 360f * motion,
                sweepAngle = 95f + 60f * activity,
                useCenter = false,
                style = Stroke(width = 2.5.dp.toPx())
            )
            // Central diamond core
            val d = 10f + 5f * pulse * activity
            drawLine(accent, Offset(cx, cy - d), Offset(cx + d, cy), 2.dp.toPx())
            drawLine(accent, Offset(cx + d, cy), Offset(cx, cy + d), 2.dp.toPx())
            drawLine(accent, Offset(cx, cy + d), Offset(cx - d, cy), 2.dp.toPx())
            drawLine(accent, Offset(cx - d, cy), Offset(cx, cy - d), 2.dp.toPx())
        }
    }
}
