package com.focusai.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal data class FocusPalette(
    val background: Color,
    val surface: Color,
    val raisedSurface: Color,
    val primary: Color,
    val cyan: Color,
    val violet: Color,
    val mint: Color,
    val text: Color,
    val muted: Color,
    val border: Color
)

internal val DarkFocusPalette = FocusPalette(
    background = Color(0xFF0B1020),
    surface = Color(0xFF151B35),
    raisedSurface = Color(0xFF1C2544),
    primary = Color(0xFF5685FF),
    cyan = Color(0xFF42D9E8),
    violet = Color(0xFF9B7BFF),
    mint = Color(0xFF65E6B3),
    text = Color(0xFFF1F4FF),
    muted = Color(0xFF929CB5),
    border = Color(0xFF2A3455)
)

internal val LightFocusPalette = FocusPalette(
    background = Color(0xFFF4F6FC),
    surface = Color(0xFFFFFFFF),
    raisedSurface = Color(0xFFE9EDFA),
    primary = Color(0xFF385FD6),
    cyan = Color(0xFF087E91),
    violet = Color(0xFF7055C8),
    mint = Color(0xFF16845D),
    text = Color(0xFF18213C),
    muted = Color(0xFF606B83),
    border = Color(0xFFD8DEEF)
)

internal val LocalFocusPalette = staticCompositionLocalOf { DarkFocusPalette }

@Composable
internal fun FocusDesignTheme(
    palette: FocusPalette,
    content: @Composable () -> Unit
) {
    val scheme = if (palette == DarkFocusPalette) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            secondary = palette.cyan,
            onSecondary = Color(0xFF06232A),
            tertiary = palette.violet,
            onTertiary = Color.White,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.raisedSurface,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            primaryContainer = Color(0xFF203665),
            onPrimaryContainer = palette.text
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            secondary = palette.cyan,
            onSecondary = Color.White,
            tertiary = palette.violet,
            onTertiary = Color.White,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.raisedSurface,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            primaryContainer = Color(0xFFDDE6FF),
            onPrimaryContainer = Color(0xFF17264C)
        )
    }

    CompositionLocalProvider(LocalFocusPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
