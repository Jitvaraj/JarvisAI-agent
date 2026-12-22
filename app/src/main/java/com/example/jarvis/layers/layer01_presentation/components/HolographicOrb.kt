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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.jarvis.core.AgentProcessingState
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.HoloBlue
import com.example.ui.theme.HoloCyan
import com.example.ui.theme.HoloDeepBlue
import com.example.ui.theme.HoloWhiteCore
import com.example.ui.theme.IceCyanSoft
import com.example.ui.theme.JarvisErrorRed
import com.example.ui.theme.JarvisWarningAmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val HUD_TICK_COUNT = 48
private const val WAVE_NODE_COUNT = 40

/**
 * High-detail, low-RAM JARVIS Holographic Core Orb.
 *
 * Memory & Allocation Design:
 *  - Pre-computes cosine/sine lookup tables once per composition.
 *  - Caches all radial/sweep Gradients and Stroke objects inside Modifier.drawWithCache
 *    (zero per-frame heap allocations during 60/120Hz animations).
 *  - Avoids heavy offscreen RenderEffect blur bitmaps, achieving volumetric depth through
 *    layered translucent plasma gradients and 3D-tilted gyroscopic gimbal rings.
 */
@Composable
fun HolographicOrb(
    processingState: AgentProcessingState,
    contentDescriptionText: String,
    modifier: Modifier = Modifier,
    orbSize: Dp = 204.dp
) {
    val isActive = processingState != AgentProcessingState.IDLE &&
        processingState != AgentProcessingState.ERROR
    val isError = processingState == AgentProcessingState.ERROR

    // Pre-computed static trig lookup tables (reused across all frames -> 0 allocations)
    val trigLut = remember {
        val tickCos = FloatArray(HUD_TICK_COUNT) { i ->
            cos((i.toFloat() / HUD_TICK_COUNT) * (2f * PI.toFloat()))
        }
        val tickSin = FloatArray(HUD_TICK_COUNT) { i ->
            sin((i.toFloat() / HUD_TICK_COUNT) * (2f * PI.toFloat()))
        }
        val waveAngles = FloatArray(WAVE_NODE_COUNT) { i ->
            (i.toFloat() / WAVE_NODE_COUNT) * (2f * PI.toFloat())
        }
        val waveCos = FloatArray(WAVE_NODE_COUNT) { i -> cos(waveAngles[i]) }
        val waveSin = FloatArray(WAVE_NODE_COUNT) { i -> sin(waveAngles[i]) }
        OrbTrigLut(tickCos, tickSin, waveAngles, waveCos, waveSin)
    }

    val targetEnergy = when (processingState) {
        AgentProcessingState.IDLE -> 0.42f
        AgentProcessingState.VALIDATING_INPUT,
        AgentProcessingState.AUTHORIZING_JGE -> 0.70f
        AgentProcessingState.REASONING_ARL,
        AgentProcessingState.RETRIEVING_CONTEXT,
        AgentProcessingState.EXECUTING_TOOL -> 0.92f
        AgentProcessingState.STREAMING_RESPONSE -> 1.0f
        AgentProcessingState.ERROR -> 0.60f
    }

    val energy by animateFloatAsState(
        targetValue = targetEnergy,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "orb_energy"
    )

    val ringAccent by animateColorAsState(
        targetValue = when {
            isError -> JarvisErrorRed
            processingState == AgentProcessingState.AUTHORIZING_JGE -> JarvisWarningAmber
            isActive -> HoloCyan
            else -> ElectricBlueBright
        },
        animationSpec = tween(380),
        label = "orb_ring_accent"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_holo_orb")

    val hudRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 8000 else 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hud_rotation"
    )

    val gimbalSpinA by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 3400 else 9200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gimbal_spin_a"
    )

    val gimbalSpinB by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 4600 else 12400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gimbal_spin_b"
    )

    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isActive) 880 else 2600,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_phase"
    )

    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 1500 else 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Box(
        modifier = modifier
            .size(orbSize)
            .semantics { contentDescription = contentDescriptionText }
            .drawWithCache {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val center = Offset(cx, cy)
                val baseRadius = size.minDimension * 0.43f
                val coreRadius = baseRadius * 0.52f

                // Cached Brushes (zero allocation per frame)
                val auraColor = if (isError) JarvisErrorRed else HoloBlue
                val outerAuraBrush = Brush.radialGradient(
                    colors = listOf(
                        auraColor.copy(alpha = 0.36f),
                        HoloCyan.copy(alpha = 0.14f),
                        HoloDeepBlue.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 1.38f
                )

                val plasmaCoreBrush = Brush.radialGradient(
                    colors = listOf(
                        HoloWhiteCore.copy(alpha = 0.96f),
                        HoloCyan.copy(alpha = 0.90f),
                        ElectricBlue.copy(alpha = 0.82f),
                        HoloDeepBlue.copy(alpha = 0.60f),
                        Color.Transparent
                    ),
                    center = Offset(cx - coreRadius * 0.16f, cy - coreRadius * 0.18f),
                    radius = coreRadius * 1.15f
                )

                val innerGlassRimBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.55f),
                        HoloCyan.copy(alpha = 0.32f),
                        Color.Transparent,
                        ElectricBlue.copy(alpha = 0.42f)
                    ),
                    start = Offset(cx - coreRadius, cy - coreRadius),
                    end = Offset(cx + coreRadius, cy + coreRadius)
                )

                val thinStroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                val mediumStroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                val gimbalStroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round)
                val glassRimStroke = Stroke(width = 1.5.dp.toPx())

                val midRadius = baseRadius * 0.78f
                val midTopLeft = Offset(cx - midRadius, cy - midRadius)
                val midArcSize = Size(midRadius * 2f, midRadius * 2f)

                val innerLensRadius = coreRadius * 0.86f
                val innerLensTopLeft = Offset(cx - innerLensRadius, cy - innerLensRadius)
                val innerLensSize = Size(innerLensRadius * 2f, innerLensRadius * 2f)

                val gimbalRadius = baseRadius * 0.96f
                val gimbalTopLeft = Offset(cx - gimbalRadius, cy - gimbalRadius)
                val gimbalArcSize = Size(gimbalRadius * 2f, gimbalRadius * 2f)

                val tickInner = baseRadius * 0.91f
                val tickOuterMinor = baseRadius * 0.96f
                val tickOuterMajor = baseRadius * 1.02f
                val waveBaseRadius = baseRadius * 0.64f
                val waveAmpPx = 3.2.dp.toPx()
                val nodeRadiusBig = 2.3.dp.toPx()
                val nodeRadiusSmall = 1.2.dp.toPx()
                val satelliteRadius = 3.2.dp.toPx()
                val minorTickStroke = 1.1.dp.toPx()
                val majorTickStroke = 1.8.dp.toPx()

                onDrawBehind {
                    // 1. Volumetric sapphire-cyan ambient aura
                    scale(scaleX = pulsePhase, scaleY = pulsePhase, pivot = center) {
                        drawCircle(
                            brush = outerAuraBrush,
                            radius = baseRadius * 1.38f,
                            center = center,
                            alpha = (0.55f + 0.45f * energy).coerceIn(0f, 1f)
                        )
                    }

                    // 2. Precision 48-tick rotating HUD dial
                    rotate(degrees = hudRotation, pivot = center) {
                        for (i in 0 until HUD_TICK_COUNT) {
                            val isMajor = i % 4 == 0
                            val c = trigLut.tickCos[i]
                            val s = trigLut.tickSin[i]
                            val outer = if (isMajor) tickOuterMajor else tickOuterMinor
                            drawLine(
                                color = ringAccent.copy(alpha = if (isMajor) 0.72f else 0.24f),
                                start = Offset(cx + c * tickInner, cy + s * tickInner),
                                end = Offset(cx + c * outer, cy + s * outer),
                                strokeWidth = if (isMajor) majorTickStroke else minorTickStroke,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // 3. 3D Tilted Gyroscopic Gimbal Ring A (perspectively compressed ellipse)
                    rotate(degrees = 28f, pivot = center) {
                        scale(scaleX = 1.0f, scaleY = 0.34f, pivot = center) {
                            rotate(degrees = gimbalSpinA, pivot = center) {
                                drawArc(
                                    color = HoloCyan.copy(alpha = 0.55f * energy + 0.22f),
                                    startAngle = 0f,
                                    sweepAngle = 210f,
                                    useCenter = false,
                                    topLeft = gimbalTopLeft,
                                    size = gimbalArcSize,
                                    style = gimbalStroke
                                )
                                drawArc(
                                    color = ElectricBlueBright.copy(alpha = 0.28f),
                                    startAngle = 228f,
                                    sweepAngle = 110f,
                                    useCenter = false,
                                    topLeft = gimbalTopLeft,
                                    size = gimbalArcSize,
                                    style = thinStroke
                                )
                                // Leading orbital node
                                drawCircle(
                                    color = HoloWhiteCore,
                                    radius = satelliteRadius,
                                    center = Offset(cx + gimbalRadius, cy)
                                )
                            }
                        }
                    }

                    // 4. 3D Tilted Gyroscopic Gimbal Ring B (orthogonal plane)
                    rotate(degrees = -34f, pivot = center) {
                        scale(scaleX = 1.0f, scaleY = 0.34f, pivot = center) {
                            rotate(degrees = gimbalSpinB, pivot = center) {
                                drawArc(
                                    color = ringAccent.copy(alpha = 0.62f),
                                    startAngle = 40f,
                                    sweepAngle = 185f,
                                    useCenter = false,
                                    topLeft = gimbalTopLeft,
                                    size = gimbalArcSize,
                                    style = gimbalStroke
                                )
                                drawCircle(
                                    color = IceCyanSoft,
                                    radius = satelliteRadius * 0.85f,
                                    center = Offset(cx - gimbalRadius, cy)
                                )
                            }
                        }
                    }

                    // 5. Counter-rotating segmented telemetry arcs
                    rotate(degrees = -hudRotation * 1.4f, pivot = center) {
                        drawArc(
                            color = HoloCyan.copy(alpha = 0.78f),
                            startAngle = 12f,
                            sweepAngle = 92f,
                            useCenter = false,
                            topLeft = midTopLeft,
                            size = midArcSize,
                            style = mediumStroke
                        )
                        drawArc(
                            color = ElectricBlueBright.copy(alpha = 0.62f),
                            startAngle = 148f,
                            sweepAngle = 116f,
                            useCenter = false,
                            topLeft = midTopLeft,
                            size = midArcSize,
                            style = thinStroke
                        )
                        drawArc(
                            color = ringAccent.copy(alpha = 0.48f),
                            startAngle = 290f,
                            sweepAngle = 52f,
                            useCenter = false,
                            topLeft = midTopLeft,
                            size = midArcSize,
                            style = mediumStroke
                        )
                    }

                    // 6. Harmonic energy wave lattice (zero heap allocations using LUT)
                    for (i in 0 until WAVE_NODE_COUNT) {
                        val disp = sin(trigLut.waveAngles[i] * 5f + wavePhase) * (waveAmpPx * energy)
                        val r = waveBaseRadius + disp
                        val px = cx + trigLut.waveCos[i] * r
                        val py = cy + trigLut.waveSin[i] * r
                        val highlight = i % 5 == 0
                        drawCircle(
                            color = if (highlight) ringAccent.copy(alpha = 0.90f) else HoloCyan.copy(alpha = 0.36f),
                            radius = if (highlight) nodeRadiusBig else nodeRadiusSmall,
                            center = Offset(px, py)
                        )
                    }

                    // 7. Luminous plasma sphere core
                    val coreScale = 0.95f + 0.05f * pulsePhase
                    scale(scaleX = coreScale, scaleY = coreScale, pivot = center) {
                        drawCircle(
                            brush = plasmaCoreBrush,
                            radius = coreRadius,
                            center = center
                        )
                        // Rotating internal caustic crescent
                        rotate(degrees = gimbalSpinA * 0.5f, pivot = center) {
                            drawArc(
                                color = HoloWhiteCore.copy(alpha = 0.38f),
                                startAngle = 210f,
                                sweepAngle = 80f,
                                useCenter = false,
                                topLeft = innerLensTopLeft,
                                size = innerLensSize,
                                style = mediumStroke
                            )
                        }
                        // Specular Fresnel glass rim
                        drawCircle(
                            brush = innerGlassRimBrush,
                            radius = coreRadius * 0.98f,
                            center = center,
                            style = glassRimStroke
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {}
}

private class OrbTrigLut(
    val tickCos: FloatArray,
    val tickSin: FloatArray,
    val waveAngles: FloatArray,
    val waveCos: FloatArray,
    val waveSin: FloatArray
)
