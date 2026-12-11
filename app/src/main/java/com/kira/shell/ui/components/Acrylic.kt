package com.kira.shell.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

@Composable
fun AcrylicCard(
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val safeBlur = blurRadius.coerceIn(0f, 64f).dp
    val safeOpacity = acrylicOpacity.coerceIn(0f, 1f)

    val style = HazeStyle(
        backgroundColor = Color(0xFF080A10),
        tint = HazeTint(Color.Black.copy(alpha = safeOpacity)),
        blurRadius = safeBlur,
    )

    var cardModifier = modifier
        .clip(shape)
        .hazeEffect(state = hazeState, style = style)
        .border(
            width = 1.dp,
            color = accentColor.copy(alpha = 0.18f).let { it },
            shape = shape,
        )

    if (onClick != null) {
        cardModifier = cardModifier.clickable(onClick = onClick)
    }

    androidx.compose.foundation.layout.Box(
        modifier = cardModifier.padding(contentPadding),
    ) {
        content()
    }
}

@Composable
fun KiraBadge(
    text: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    androidx.compose.material3.Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = accentColor.copy(alpha = 0.14f),
        contentColor = Color.White,
        tonalElevation = 0.dp,
    ) {
        androidx.compose.material3.Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            color = accentColor.copy(alpha = 0.95f),
        )
    }
}

@Composable
fun SectionTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.Column(modifier = modifier) {
        androidx.compose.material3.Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
        )
        if (subtitle != null) {
            androidx.compose.material3.Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
