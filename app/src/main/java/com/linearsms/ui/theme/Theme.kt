package com.linearsms.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.linearsms.data.preferences.AppFontSize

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
    fontSize: AppFontSize = AppFontSize.DEFAULT,
    darkTheme: Boolean = true, // Enforce dark monochrome Linear aesthetic
    content: @Composable () -> Unit
) {
    val currentDensity = LocalDensity.current
    val scaledDensity = remember(currentDensity, fontSize) {
        Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale * fontSize.scaleFactor
        )
    }

    CompositionLocalProvider(
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = MonochromeDarkScheme,
            typography = Typography,
            content = content
        )
    }
}
