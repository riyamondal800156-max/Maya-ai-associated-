package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.example.voice.VoicePhase
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun WaveformBar(
    phase: VoicePhase,
    rmsLevel: Float,
    modifier: Modifier = Modifier,
    barCount: Int = 18
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val transition = rememberInfiniteTransition(label = "waveform")
    val tick by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveform_tick"
    )

    val activeColor = when (phase) {
        VoicePhase.LISTENING -> primary
        VoicePhase.PROCESSING -> secondary
        VoicePhase.SPEAKING -> tertiary
        VoicePhase.IDLE -> primary.copy(alpha = 0.45f)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp)
    ) {
        val totalWidth = size.width
        val maxHeight = size.height
        val barWidth = (totalWidth / (barCount * 2f)).coerceAtLeast(3.dp.toPx())
        val gap = (totalWidth - barCount * barWidth) / (barCount - 1).coerceAtLeast(1)

        for (i in 0 until barCount) {
            val normalizedPos = abs((i - (barCount - 1) / 2f) / (barCount / 2f))
            val envelope = (1f - normalizedPos * 0.65f).coerceIn(0.25f, 1f)
            val wave = abs(sin(tick + i * 0.55f))
            val energy = when (phase) {
                VoicePhase.LISTENING -> (0.2f + rmsLevel * 0.85f) * (0.45f + 0.55f * wave) * envelope
                VoicePhase.SPEAKING -> (0.28f + 0.68f * wave) * envelope
                VoicePhase.PROCESSING -> (0.22f + 0.4f * wave) * envelope
                VoicePhase.IDLE -> 0.14f
            }
            val barHeight = (maxHeight * energy).coerceIn(4.dp.toPx(), maxHeight)
            val x = i * (barWidth + gap)
            val y = (maxHeight - barHeight) / 2f

            drawRoundRect(
                color = activeColor.copy(alpha = 0.45f + energy * 0.55f),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
