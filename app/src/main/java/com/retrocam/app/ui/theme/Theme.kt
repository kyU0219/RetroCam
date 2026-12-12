package com.retrocam.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val RetroCamColorScheme = darkColorScheme(
    primary = RetroAmber,
    onPrimary = ObsidianBackground,
    primaryContainer = RetroAmberContainer,
    onPrimaryContainer = CrispWhite,
    secondary = CrispWhite,
    onSecondary = ObsidianBackground,
    background = ObsidianBackground,
    onBackground = CrispWhite,
    surface = CharcoalSurface,
    onSurface = CrispWhite,
    surfaceVariant = CharcoalSurfaceVariant,
    onSurfaceVariant = MutedSilver,
    error = SoftError,
    onError = ObsidianBackground
)

@Composable
fun RetroCamTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RetroCamColorScheme,
        typography = RetroCamTypography,
        content = content
    )
}
