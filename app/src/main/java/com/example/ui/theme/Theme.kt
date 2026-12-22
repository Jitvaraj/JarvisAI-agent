package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val JarvisColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = JarvisDeepBlack,
    primaryContainer = ElectricBlueDim,
    onPrimaryContainer = IceCyanSoft,
    secondary = IceCyan,
    onSecondary = JarvisDeepBlack,
    secondaryContainer = IceCyanDim,
    onSecondaryContainer = IceCyan,
    tertiary = ElectricBlueBright,
    onTertiary = JarvisDeepBlack,
    tertiaryContainer = ElectricBlueDim,
    onTertiaryContainer = IceCyanSoft,
    background = JarvisDeepBlack,
    onBackground = JarvisTextPrimary,
    surface = JarvisSurfaceDark,
    onSurface = JarvisTextPrimary,
    surfaceVariant = JarvisSurfaceElevated,
    onSurfaceVariant = JarvisTextSecondary,
    surfaceContainerLowest = JarvisDeepBlack,
    surfaceContainerLow = JarvisMidnightBlack,
    surfaceContainer = JarvisSurfaceDark,
    surfaceContainerHigh = JarvisSurfaceElevated,
    outline = JarvisHairlineBorder,
    outlineVariant = JarvisHairlineBorder,
    error = JarvisErrorRed,
    onError = JarvisDeepBlack,
    errorContainer = JarvisErrorContainer,
    onErrorContainer = JarvisErrorRed
)

val JarvisShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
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
