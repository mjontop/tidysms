package com.linearsms.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class LinearColorPalette(
    val background: Color,
    val surface: Color,
    val card: Color,
    val border: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val otpBadgeBg: Color,
    val otpBadgeText: Color,
    val otpBadgeBorder: Color,
    val outgoingBubbleBg: Color,
    val outgoingBubbleBorder: Color,
    val isDark: Boolean
)

val DarkLinearPalette = LinearColorPalette(
    background = Color(0xFF000000),         // PureBlack
    surface = Color(0xFF09090B),            // ObsidianSurface
    card = Color(0xFF121214),               // ObsidianCard
    border = Color(0xFF27272A),             // ObsidianBorder
    borderSubtle = Color(0xFF1E1E22),       // ObsidianBorderSubtle
    textPrimary = Color(0xFFF4F4F5),        // TextPrimary
    textSecondary = Color(0xFFA1A1AA),      // TextSecondary
    textTertiary = Color(0xFF71717A),       // TextTertiary
    badgeBg = Color(0xFF18181B),
    badgeText = Color(0xFFD4D4D8),
    otpBadgeBg = Color(0xFF1E1E2E),
    otpBadgeText = Color(0xFF818CF8),
    otpBadgeBorder = Color(0xFF3730A3),
    outgoingBubbleBg = Color(0xFF1B213C),   // Deep Obsidian-Blue for sent messages
    outgoingBubbleBorder = Color(0xFF343F76),
    isDark = true
)

val LightLinearPalette = LinearColorPalette(
    background = Color(0xFFFFFFFF),         // Clean pure white background
    surface = Color(0xFFF4F4F6),            // Subtle light gray surface
    card = Color(0xFFFFFFFF),               // Clean white card surface
    border = Color(0xFFE4E4E7),             // Crisp subtle light border
    borderSubtle = Color(0xFFF4F4F5),       // Ultra subtle divider/border
    textPrimary = Color(0xFF18181B),        // Deep rich high-contrast dark text
    textSecondary = Color(0xFF52525B),      // Medium dark gray secondary text
    textTertiary = Color(0xFFA1A1AA),       // Subtle tertiary text
    badgeBg = Color(0xFFF4F4F5),
    badgeText = Color(0xFF27272A),
    otpBadgeBg = Color(0xFFEEF2FF),
    otpBadgeText = Color(0xFF4338CA),
    otpBadgeBorder = Color(0xFFC7D2FE),
    outgoingBubbleBg = Color(0xFFE8ECFF),   // Crisp soft indigo-blue for sent messages in light theme
    outgoingBubbleBorder = Color(0xFFBCC6F8),
    isDark = false
)

val LocalLinearColors = staticCompositionLocalOf { DarkLinearPalette }

// Dynamic color properties resolving based on active theme mode:
val PureBlack: Color
    @Composable
    get() = LocalLinearColors.current.background

val ObsidianSurface: Color
    @Composable
    get() = LocalLinearColors.current.surface

val ObsidianCard: Color
    @Composable
    get() = LocalLinearColors.current.card

val ObsidianBorder: Color
    @Composable
    get() = LocalLinearColors.current.border

val ObsidianBorderSubtle: Color
    @Composable
    get() = LocalLinearColors.current.borderSubtle

val TextPrimary: Color
    @Composable
    get() = LocalLinearColors.current.textPrimary

val TextSecondary: Color
    @Composable
    get() = LocalLinearColors.current.textSecondary

val TextTertiary: Color
    @Composable
    get() = LocalLinearColors.current.textTertiary

val BadgeBg: Color
    @Composable
    get() = LocalLinearColors.current.badgeBg

val BadgeText: Color
    @Composable
    get() = LocalLinearColors.current.badgeText

val OtpBadgeBg: Color
    @Composable
    get() = LocalLinearColors.current.otpBadgeBg

val OtpBadgeText: Color
    @Composable
    get() = LocalLinearColors.current.otpBadgeText

val OtpBadgeBorder: Color
    @Composable
    get() = LocalLinearColors.current.otpBadgeBorder

val OutgoingBubbleBg: Color
    @Composable
    get() = LocalLinearColors.current.outgoingBubbleBg

val OutgoingBubbleBorder: Color
    @Composable
    get() = LocalLinearColors.current.outgoingBubbleBorder

// Static brand & state accent colors
val LinearAccent = Color(0xFF5E6AD2)
val LinearAccentHover = Color(0xFF6E7BE8)
val DangerRed = Color(0xFFEF4444)
val SuccessGreen = Color(0xFF22C55E)
