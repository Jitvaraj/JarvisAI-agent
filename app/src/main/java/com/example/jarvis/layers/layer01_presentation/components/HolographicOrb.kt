package com.example.jarvis.layers.layer01_presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.jarvis.core.AgentProcessingState
import com.example.ui.theme.ElectricGreen
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.HoloBlue
import com.example.ui.theme.HoloCyan
import com.example.ui.theme.HoloDeepBlue
import com.example.ui.theme.JarvisErrorRed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Large animated blue holographic orb serving as JARVIS's central visual identity.
 * Smoothly modulates orbital velocity, harmonic pulse amplitude, and subtle electric
 * green/cyan resonance depending on the active AgentProcessingState.
 */
@Composable
fun HolographicOrb(
    processingState: AgentProcessingState,
    contentDescriptionText: String,
    modifier: Modifier = Modifier,
    orbSize: Dp = 196.dp
) {
    val isActive = processingState != AgentProcessingState.IDLE &&
        processingState != AgentProcessingState.ERROR
    val isError = processingState == AgentProcessingState.ERROR

    val targetEnergy = when (processingState) {
        AgentProcessingState.IDLE -> 0.35f
        AgentProcessingState.VALIDATING_INPUT,
        AgentProcessingState.AUTHORIZING_JGE -> 0.65f
        AgentProcessingState.REASONING_ARL,
        AgentProcessingState.RETRIEVING_CONTEXT,
        AgentProcessingState.EXECUTING_TOOL -> 0.90f
        AgentProcessingState.STREAMING_RESPONSE -> 1.0f
        AgentProcessingState.ERROR -> 0.55f
    }

    val energy by animateFloatAsState(
        targetValue = targetEnergy,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "orb_energy"
    )

    val accentRingColor by animateColorAsState(
        targetValue = when {
            isError -> JarvisErrorRed
            processingState == AgentProcessingState.AUTHORIZING_JGE -> ElectricLime
            isActive -> ElectricGreen
            else -> HoloCyan
        },
        animationSpec = tween(400),
        label = "orb_accent_color"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_orb_anim")

    val primaryRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 6500 else 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "primary_rotation"
    )

    val counterRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 9000 else 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counter_rotation"
    )

    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isActive) 950 else 2600,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_phase"
    )

    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 1800 else 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Box(
        modifier = modifier
            .size(orbSize)
            .semantics { contentDescription = contentDescriptionText },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.44f

            // 1. Deep atmospheric holographic aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isError) JarvisErrorRed else HoloBlue).copy(alpha = 0.34f * energy * pulsePhase),
                        HoloCyan.copy(alpha = 0.16f * energy),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 1.38f * pulsePhase
                ),
                radius = baseRadius * 1.38f * pulsePhase,
                center = center
            )

            // 2. Outer calibrated dashed telemetry ring
            rotate(degrees = primaryRotation, pivot = center) {
                val outerRadius = baseRadius * 0.98f
                val topLeft = Offset(center.x - outerRadius, center.y - outerRadius)
                val arcSize = Size(outerRadius * 2f, outerRadius * 2f)
                for (segment in 0 until 6) {
                    val startAngle = segment * 60f + 8f
                    drawArc(
                        color = accentRingColor.copy(alpha = if (segment % 2 == 0) 0.55f else 0.22f),
                        startAngle = startAngle,
                        sweepAngle = 36f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // 3. Counter-rotating inner holographic lattice ring
            rotate(degrees = counterRotation, pivot = center) {
                val midRadius = baseRadius * 0.80f
                val topLeft = Offset(center.x - midRadius, center.y - midRadius)
                val arcSize = Size(midRadius * 2f, midRadius * 2f)
                drawArc(
                    color = HoloCyan.copy(alpha = 0.72f),
                    startAngle = 0f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = HoloBlue.copy(alpha = 0.65f),
                    startAngle = 160f,
                    sweepAngle = 135f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // 4. Luminous holographic core sphere
            val coreRadius = baseRadius * 0.56f * (0.94f + 0.06f * pulsePhase)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE0FAFF).copy(alpha = 0.92f),
                        HoloCyan.copy(alpha = 0.88f),
                        HoloBlue.copy(alpha = 0.72f),
                        HoloDeepBlue.copy(alpha = 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(center.x - coreRadius * 0.14f, center.y - coreRadius * 0.16f),
                    radius = coreRadius * 1.15f
                ),
                radius = coreRadius,
                center = center
            )

            // 5. Harmonic energy wave ring reacting to processing energy
            val waveRadius = baseRadius * 0.66f
            val points = 36
            for (i in 0 until points) {
                val angle = (i.toFloat() / points) * (2f * PI.toFloat())
                val displacement = sin(angle * 4f + wavePhase) * (3.5.dp.toPx() * energy)
                val r = waveRadius + displacement
                val px = center.x + cos(angle) * r
                val py = center.y + sin(angle) * r
                drawCircle(
                    color = if (i % 6 == 0) accentRingColor.copy(alpha = 0.85f) else HoloCyan.copy(alpha = 0.42f),
                    radius = if (i % 6 == 0) 2.4.dp.toPx() else 1.3.dp.toPx(),
                    center = Offset(px, py)
                )
            }

            // 6. Specular glass rim highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.25f),
                radius = coreRadius * 0.98f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    }
}
