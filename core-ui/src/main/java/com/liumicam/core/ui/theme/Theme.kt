package com.liumicam.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LumicamColorScheme = darkColorScheme(
    primary = LumicamCyan,
    onPrimary = Color(0xFF002733),
    secondary = LumicamCyanSoft,
    background = LumicamBlack,
    onBackground = LumicamWhite,
    surface = LumicamSurface,
    onSurface = LumicamWhite,
    surfaceVariant = LumicamSurfaceAlt,
    onSurfaceVariant = LumicamMuted,
    outline = LumicamGlassStrong,
    error = LumicamDanger
)

@Composable
fun LumicamTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LumicamColorScheme, typography = LumicamTypography, content = content)
}
