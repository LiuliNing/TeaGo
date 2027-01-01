package com.teago.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

/**
 * TeaGo 根主题包装器，注入 [LocalTeaGoPalette] 并同步配置 Material3 ColorScheme。
 */
@Composable
fun TeaGoTheme(
    palette: TeaGoPalette = TeaGoDefaultLightPalette,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primaryContainer,
            onPrimary = Color.White,
            primaryContainer = palette.primaryFixed,
            onPrimaryContainer = palette.primary,
            secondary = palette.secondary,
            onSecondary = Color.White,
            secondaryContainer = palette.secondaryFixed,
            onSecondaryContainer = palette.secondaryFixedText,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceContainer,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.outline,
            outlineVariant = palette.border,
            error = palette.error,
            errorContainer = palette.errorContainer,
            onErrorContainer = palette.onErrorContainer,
        )
    } else {
        lightColorScheme(
            primary = palette.primaryContainer,
            onPrimary = Color.White,
            primaryContainer = palette.primaryFixed,
            onPrimaryContainer = palette.primary,
            secondary = palette.secondary,
            onSecondary = Color.White,
            secondaryContainer = palette.secondaryFixed,
            onSecondaryContainer = palette.secondaryFixedText,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceContainer,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.outline,
            outlineVariant = palette.border,
            error = palette.error,
            errorContainer = palette.errorContainer,
            onErrorContainer = palette.onErrorContainer,
        )
    }

    CompositionLocalProvider(LocalTeaGoPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
