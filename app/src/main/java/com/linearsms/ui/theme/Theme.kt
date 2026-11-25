package com.linearsms.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val MonochromeDarkScheme = darkColorScheme(
    primary = LinearAccent,
    onPrimary = TextPrimary,
    primaryContainer = ObsidianCard,
    onPrimaryContainer = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    background = PureBlack,
    onBackground = TextPrimary,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorderSubtle
)

@Composable
fun LinearSmsTheme(
    darkTheme: Boolean = true, // Enforce dark monochrome Linear aesthetic
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MonochromeDarkScheme,
        typography = Typography,
        content = content
    )
}
