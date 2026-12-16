package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VexoraDarkColorScheme = darkColorScheme(
    primary = VexoraNeonViolet,
    onPrimary = VexoraTextPrimary,
    primaryContainer = VexoraVioletDeep,
    onPrimaryContainer = VexoraTextPrimary,
    secondary = VexoraElectricBlue,
    onSecondary = VexoraTextPrimary,
    secondaryContainer = VexoraBlueDeep,
    onSecondaryContainer = VexoraTextPrimary,
    tertiary = VexoraCyanGlow,
    onTertiary = VexoraVoidBlack,
    background = VexoraVoidBlack,
    onBackground = VexoraTextPrimary,
    surface = VexoraSurface,
    onSurface = VexoraTextPrimary,
    surfaceVariant = VexoraSurfaceElevated,
    onSurfaceVariant = VexoraTextSecondary,
    outline = VexoraCardBorder,
    outlineVariant = VexoraCardBorderBright,
    error = VexoraStatusInactive,
    onError = VexoraTextPrimary
)

val VexoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VexoraTvTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VexoraDarkColorScheme,
        typography = VexoraTypography,
        shapes = VexoraShapes,
        content = content
    )
}
