package com.example.jarvis.layers.layer01_presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassHighlightSheen
import com.example.ui.theme.GlassPanelFill
import com.example.ui.theme.HoloDeepBlue
import com.example.ui.theme.IceCyan
import com.example.ui.theme.JarvisDeepBlack
import com.example.ui.theme.JarvisMidnightBlack

/**
 * Low-RAM atmospheric blue-black backdrop with cached radial refraction blooms.
 * Avoids heavy offscreen RenderEffect blurs while giving translucent glass surfaces
 * genuine depth and blue light diffusion.
 */
@Composable
fun JarvisGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.drawWithCache {
            val baseBrush = Brush.verticalGradient(
                colors = listOf(JarvisDeepBlack, JarvisMidnightBlack, JarvisDeepBlack)
            )
            val topAura = Brush.radialGradient(
                colors = listOf(
                    ElectricBlue.copy(alpha = 0.16f),
                    HoloDeepBlue.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, size.height * 0.18f),
                radius = size.maxDimension * 0.55f
            )
            val lowerAura = Brush.radialGradient(
                colors = listOf(
                    IceCyan.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.82f, size.height * 0.86f),
                radius = size.maxDimension * 0.45f
            )
            onDrawBehind {
                drawRect(baseBrush)
                drawRect(topAura)
                drawRect(lowerAura)
            }
        },
        content = content
    )
}

/**
 * Reusable Glassmorphism container using translucent sapphire-black fill,
 * subtle top-down frost sheen, and diagonal luminous ice-blue rim border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    fillColor: Color = GlassPanelFill,
    brightRimColor: Color = GlassBorderBright,
    subtleRimColor: Color = GlassBorderSubtle,
    borderWidth: Dp = 1.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderBrush = Brush.linearGradient(
        colors = listOf(brightRimColor, subtleRimColor, brightRimColor.copy(alpha = 0.18f))
    )
    val sheenBrush = Brush.verticalGradient(
        colors = listOf(GlassHighlightSheen, Color.Transparent, Color.Black.copy(alpha = 0.14f))
    )

    Column(
        modifier = modifier
            .clip(shape)
            .background(fillColor)
            .background(sheenBrush)
            .border(width = borderWidth, brush = borderBrush, shape = shape),
        content = content
    )
}

@Composable
fun GlassPill(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    fillColor: Color = GlassPanelFill,
    borderColor: Color = GlassBorderBright,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(50)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = fillColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier,
            content = content
        )
    } else {
        Surface(
            shape = shape,
            color = fillColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier,
            content = content
        )
    }
}
