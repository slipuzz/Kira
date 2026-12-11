package com.kira.shell.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

@Composable
fun KiraTheme(
    accentColor: Color = Color(0xFF7C4DFF),
    content: @Composable () -> Unit,
) {
    val accent = accentColor
    val onAccent = if (accent.luminance() > 0.55f) Color.Black else Color.White

    val colorScheme = darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent.copy(alpha = 0.22f),
        onPrimaryContainer = Color.White,
        secondary = accent.copy(alpha = 0.78f),
        onSecondary = onAccent,
        secondaryContainer = accent.copy(alpha = 0.16f),
        onSecondaryContainer = Color.White,
        tertiary = accent,
        onTertiary = onAccent,
        background = Color(0xFF07090F),
        onBackground = Color(0xFFF4F4F8),
        surface = Color(0xFF11141D),
        onSurface = Color.White,
        surfaceVariant = Color(0xFF1A1F2C),
        onSurfaceVariant = Color(0xFFB8BDC9),
        surfaceTint = accent,
        inverseSurface = Color(0xFFF4F4F8),
        inverseOnSurface = Color(0xFF10131C),
        error = Color(0xFFFF6B6B),
        onError = Color.Black,
        outline = Color.White.copy(alpha = 0.18f),
        outlineVariant = Color.White.copy(alpha = 0.10f),
        scrim = Color.Black.copy(alpha = 0.72f),
    )

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}

@Composable
fun kiraDarkTheme(): Boolean = true || isSystemInDarkTheme()
