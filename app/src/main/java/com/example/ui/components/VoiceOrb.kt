package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.MayaThemeTokens
import com.example.voice.VoicePhase

@Composable
fun VoiceOrb(
    phase: VoicePhase,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 196.dp
) {
    val tokens = MayaThemeTokens.colors
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val transition = rememberInfiniteTransition(label = "orb_transition")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (phase == VoicePhase.IDLE) 3400 else 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    VoicePhase.PROCESSING -> 1800
                    VoicePhase.LISTENING -> 5000
                    VoicePhase.SPEAKING -> 3800
                    VoicePhase.IDLE -> 14000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_spin"
    )

    val rmsScale by animateFloatAsState(
        targetValue = when (phase) {
            VoicePhase.LISTENING -> 1f + (rmsLevel * 0.14f)
            VoicePhase.SPEAKING -> 1.03f + (pulse * 0.05f)
            VoicePhase.PROCESSING -> 1.02f
            VoicePhase.IDLE -> 1f + (pulse * 0.025f)
        },
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.65f),
        label = "rms_scale"
    )

    val innerSize = orbSize * 0.64f
    val ringColor = when (phase) {
        VoicePhase.LISTENING -> primary
        VoicePhase.PROCESSING -> secondary
        VoicePhase.SPEAKING -> tertiary
        VoicePhase.IDLE -> primary.copy(alpha = 0.55f)
    }

    Box(
        modifier = modifier
            .size(orbSize)
            .testTag("maya_voice_orb")
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = orbSize / 2, color = primary),
                onClickLabel = stringResource(R.string.cd_maya_orb),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = this.center

            if (tokens.ambientGlowEnabled) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ringColor.copy(alpha = if (phase == VoicePhase.IDLE) 0.22f else 0.36f),
                            secondary.copy(alpha = if (phase == VoicePhase.IDLE) 0.08f else 0.16f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius * (0.94f + (if (phase == VoicePhase.LISTENING) rmsLevel * 0.06f else pulse * 0.04f))
                    ),
                    radius = radius,
                    center = center
                )
            }

            // Outer breathing halo ring
            val outerRingRadius = radius * (0.76f + pulse * 0.06f + if (phase == VoicePhase.LISTENING) rmsLevel * 0.08f else 0f)
            drawCircle(
                color = ringColor.copy(alpha = if (phase == VoicePhase.IDLE) 0.18f else 0.40f),
                radius = outerRingRadius,
                center = center,
                style = Stroke(width = if (phase == VoicePhase.LISTENING) 2.5.dp.toPx() else 1.2.dp.toPx())
            )

            // Rotating luminous arc
            rotate(degrees = spin, pivot = center) {
                val arcRadius = radius * 0.72f
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            ringColor.copy(alpha = 0.85f),
                            secondary.copy(alpha = 0.65f),
                            Color.Transparent
                        ),
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(center.x - arcRadius, center.y - arcRadius),
                    size = androidx.compose.ui.geometry.Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(
                        width = if (phase == VoicePhase.IDLE) 2.dp.toPx() else 3.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                )
            }
        }

        // Core generated glass acoustic sphere
        Box(
            modifier = Modifier
                .size(innerSize)
                .scale(rmsScale)
                .clip(CircleShape)
                .background(Color(0xFF0A0F1A))
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            ringColor.copy(alpha = 0.85f),
                            secondary.copy(alpha = 0.45f)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_maya_hero_orb),
                contentDescription = stringResource(R.string.cd_maya_orb),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle phase tint overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                ringColor.copy(alpha = if (phase == VoicePhase.IDLE) 0.08f else 0.24f)
                            )
                        )
                    )
            )
        }
    }
}
