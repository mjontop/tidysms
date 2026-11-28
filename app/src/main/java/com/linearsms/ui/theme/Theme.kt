package com.linearsms.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.linearsms.data.preferences.AppFontSize
import com.linearsms.data.preferences.ThemeMode

private val MonochromeDarkScheme = darkColorScheme(
    primary = LinearAccent,
    onPrimary = Color(0xFFF4F4F5),
    primaryContainer = Color(0xFF121214),
    onPrimaryContainer = Color(0xFFF4F4F5),
    surface = Color(0xFF09090B),
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF121214),
    onSurfaceVariant = Color(0xFFA1A1AA),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF4F4F5),
    outline = Color(0xFF27272A),
    outlineVariant = Color(0xFF1E1E22)
)

private val MonochromeLightScheme = lightColorScheme(
    primary = LinearAccent,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF4F4F6),
    onPrimaryContainer = Color(0xFF18181B),
    surface = Color(0xFFF4F4F6),
    onSurface = Color(0xFF18181B),
    surfaceVariant = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF52525B),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF18181B),
    outline = Color(0xFFE4E4E7),
    outlineVariant = Color(0xFFF4F4F5)
)

@Composable
fun LinearSmsTheme(
    fontSize: AppFontSize = AppFontSize.DEFAULT,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val linearColors = if (isDark) DarkLinearPalette else LightLinearPalette
    val colorScheme = if (isDark) MonochromeDarkScheme else MonochromeLightScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    val currentDensity = LocalDensity.current
    val scaledDensity = remember(currentDensity, fontSize) {
        Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale * fontSize.scaleFactor
        )
    }

    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalLinearColors provides linearColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
