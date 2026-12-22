package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val JarvisColorScheme = darkColorScheme(
    primary = ElectricGreen,
    onPrimary = JarvisDeepBlack,
    primaryContainer = ElectricGreenDim,
    onPrimaryContainer = ElectricLime,
    secondary = ElectricLimeCore,
    onSecondary = JarvisDeepBlack,
    secondaryContainer = ElectricLimeDim,
    onSecondaryContainer = ElectricLime,
    tertiary = HoloCyan,
    onTertiary = JarvisDeepBlack,
    tertiaryContainer = HoloCyanMuted,
    onTertiaryContainer = HoloCyan,
    background = JarvisDeepBlack,
    onBackground = JarvisTextPrimary,
    surface = JarvisSurfaceDark,
    onSurface = JarvisTextPrimary,
    surfaceVariant = JarvisSurfaceElevated,
    onSurfaceVariant = JarvisTextSecondary,
    surfaceContainerLowest = JarvisDeepBlack,
    surfaceContainerLow = JarvisSurfaceDark,
    surfaceContainer = JarvisSurfaceElevated,
    surfaceContainerHigh = JarvisSurfaceHigh,
    outline = JarvisHairlineBorder,
    outlineVariant = JarvisHairlineBorder,
    error = JarvisErrorRed,
    onError = JarvisDeepBlack,
    errorContainer = JarvisErrorContainer,
    onErrorContainer = JarvisErrorRed
)

val JarvisShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JarvisTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = JarvisColorScheme,
        typography = JarvisTypography,
        shapes = JarvisShapes,
        content = content
    )
}
