package com.shizukutrackpad.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Space-gray palette after Apple's Magic Trackpad and macOS dark appearance:
 * black chassis, graphite deck and keycaps, a softly lit aluminium-glass pad,
 * and the macOS system blue as the single accent.
 */
object TrackpadTokens {
    val ChassisBlack = Color(0xFF000000)
    val DeckSurface = Color(0xFF1C1C1E)
    val KeycapSurface = Color(0xFF2C2C2E)
    val KeycapModifier = Color(0xFF242426)
    val SurfacePressed = Color(0xFF3A3A3C)

    // Trackpad glass: a gentle top-to-bottom falloff, lit edge on top
    val PadTop = Color(0xFF2F2F32)
    val PadBottom = Color(0xFF232326)
    val PadEdgeLight = Color(0x24FFFFFF)
    val PadEdgeShade = Color(0x0AFFFFFF)
    val PadPressed = Color(0x14FFFFFF)
    val PadSeam = Color(0x1AFFFFFF)
    val FingerGlow = Color(0x2EFFFFFF)

    val Hairline = Color(0xFF2C2C2E)
    val KeycapBorder = Color(0xFF3A3A3C)
    val KeycapSkirt = Color(0xFF111113)

    val InkPrimary = Color(0xFFF5F5F7)
    val InkSecondary = Color(0xFF98989D)
    // >= 4.5:1 on DeckSurface and the pad
    val InkMuted = Color(0xFF8E8E93)
    val InkGhost = Color(0xFF48484A)
    val InkInverse = Color(0xFF1C1C1E)

    // Visible inactive track for sliders (3:1 on DeckSurface)
    val TrackInactive = Color(0xFF636366)

    // macOS system blue (dark appearance)
    val AccentSignal = Color(0xFF0A84FF)

    // Strictly for 6dp hardware status LED dots & error copy
    val LedOnline = Color(0xFF22C55E)
    val LedWarn = Color(0xFFF59E0B)
    // Warn LED variant for light (InkPrimary) pills
    val LedWarnOnLight = Color(0xFFB45309)
    val LedError = Color(0xFFEF4444)
}

/**
 * Type scale. Interactive and informative text never goes below [Caption] (12sp);
 * [Micro] is reserved for the decorative cursor-coordinate readout, which is hidden from screen readers.
 */
object TrackpadType {
    val Micro = 9.sp
    val Tag = 11.sp
    val Caption = 12.sp
    val Label = 13.sp
    val Body = 14.sp
    val Title = 16.sp
}

/** Corner radii: S for controls and keycaps, M for large (48dp) buttons, L for the trackpad glass. */
object TrackpadRadius {
    val S = 7.dp
    val M = 12.dp
    val L = 22.dp
}

private val HardwareDarkColors = darkColorScheme(
    primary = TrackpadTokens.InkPrimary,
    onPrimary = TrackpadTokens.InkInverse,
    secondary = TrackpadTokens.AccentSignal,
    onSecondary = TrackpadTokens.InkInverse,
    background = TrackpadTokens.ChassisBlack,
    onBackground = TrackpadTokens.InkPrimary,
    surface = TrackpadTokens.DeckSurface,
    onSurface = TrackpadTokens.InkPrimary,
    surfaceVariant = TrackpadTokens.KeycapSurface,
    onSurfaceVariant = TrackpadTokens.InkSecondary,
    outline = TrackpadTokens.Hairline,
    outlineVariant = TrackpadTokens.KeycapBorder,
    error = TrackpadTokens.LedError,
    onError = TrackpadTokens.InkPrimary
)

/**
 * Text sizes come from [TrackpadType]. The Material base styles only supply the font, so drop their
 * fixed line heights (e.g. bodyLarge's 24sp) and letter-spacing, which bloat and loosen small labels.
 */
private val HardwareTypography = Typography().let { base ->
    base.copy(
        bodyLarge = base.bodyLarge.copy(lineHeight = TextUnit.Unspecified, letterSpacing = 0.sp),
        bodyMedium = base.bodyMedium.copy(lineHeight = TextUnit.Unspecified, letterSpacing = 0.sp),
        bodySmall = base.bodySmall.copy(lineHeight = TextUnit.Unspecified, letterSpacing = 0.sp),
        labelLarge = base.labelLarge.copy(lineHeight = TextUnit.Unspecified, letterSpacing = 0.sp)
    )
}

@Composable
fun ShizukuTrackpadTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HardwareDarkColors,
        typography = HardwareTypography,
        content = content
    )
}
