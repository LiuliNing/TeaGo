package com.teago.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TeaGoLightColorScheme = lightColorScheme(
    primary = TeaGoColors.PrimaryContainer,
    onPrimary = Color.White,
    primaryContainer = TeaGoColors.PrimaryFixed,
    onPrimaryContainer = TeaGoColors.Primary,
    secondary = TeaGoColors.Secondary,
    onSecondary = Color.White,
    secondaryContainer = TeaGoColors.SecondaryFixed,
    onSecondaryContainer = TeaGoColors.SecondaryFixedText,
    background = TeaGoColors.Background,
    onBackground = TeaGoColors.TextPrimary,
    surface = TeaGoColors.Surface,
    onSurface = TeaGoColors.TextPrimary,
    surfaceVariant = TeaGoColors.SurfaceContainer,
    onSurfaceVariant = TeaGoColors.TextSecondary,
    outline = TeaGoColors.Outline,
    outlineVariant = TeaGoColors.Border,
    error = TeaGoColors.Error,
    errorContainer = TeaGoColors.ErrorContainer,
    onErrorContainer = TeaGoColors.OnErrorContainer,
)

@Composable
fun TeaGoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TeaGoLightColorScheme,
        content = content,
    )
}
