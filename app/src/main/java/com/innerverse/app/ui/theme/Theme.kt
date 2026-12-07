package com.innerverse.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.innerverse.app.domain.model.ThemeMode

@Immutable
data class InnerverseExtendedColors(
    val goldAccent: Color,
    val goldText: Color,
    val violetFill: Color,
    val electricAccent: Color,
    val celestialAccent: Color,
    val highContrastVioletText: Color,
    val highContrastCelestialText: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val starColor: Color,
    val isDark: Boolean
)

val LocalInnerverseColors = staticCompositionLocalOf {
    InnerverseExtendedColors(
        goldAccent = MutedGold,
        goldText = LuminousGold,
        violetFill = CosmicViolet,
        electricAccent = ElectricPurple,
        celestialAccent = CelestialBlue,
        highContrastVioletText = SoftLavenderHighlight,
        highContrastCelestialText = CelestialMist,
        glassSurface = SurfaceDeepNavy.copy(alpha = 0.84f),
        glassBorder = ElectricPurple.copy(alpha = 0.24f),
        starColor = SoftWhite,
        isDark = true
    )
}

private val InnerverseDarkScheme = darkColorScheme(
    primary = CosmicViolet,
    onPrimary = SoftWhite,
    primaryContainer = Color(0xFF2B1B54),
    onPrimaryContainer = SoftWhite,
    secondary = CelestialBlue,
    onSecondary = SoftWhite,
    secondaryContainer = Color(0xFF1D2047),
    onSecondaryContainer = CelestialMist,
    tertiary = MutedGold,
    onTertiary = MidnightBlack,
    tertiaryContainer = Color(0xFF332914),
    onTertiaryContainer = LuminousGold,
    background = MidnightBlack,
    onBackground = SoftWhite,
    surface = SurfaceDeepNavy,
    onSurface = SoftWhite,
    surfaceVariant = SurfaceElevatedNavy,
    onSurfaceVariant = SecondaryLavender,
    surfaceContainerLow = Color(0xFF0D0D1D),
    surfaceContainer = SurfaceDeepNavy,
    surfaceContainerHigh = SurfaceElevatedNavy,
    surfaceContainerHighest = SurfaceOverlayNavy,
    outline = SubtleOutlineDark,
    outlineVariant = Color(0xFF202042),
    error = SoftCoralError,
    onError = MidnightBlack
)

private val InnerverseLightScheme = lightColorScheme(
    primary = DawnCosmicViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = DawnCelestialBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF1E1B4B),
    tertiary = DawnAntiqueGold,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    background = DawnIvory,
    onBackground = DawnInkPrimary,
    surface = DawnSurface,
    onSurface = DawnInkPrimary,
    surfaceVariant = DawnSurfaceVariant,
    onSurfaceVariant = DawnInkSecondary,
    surfaceContainerLow = Color(0xFFFAF9FE),
    surfaceContainer = DawnSurface,
    surfaceContainerHigh = DawnSurfaceVariant,
    surfaceContainerHighest = Color(0xFFE2DCF5),
    outline = DawnOutline,
    outlineVariant = Color(0xFFE8E3F6),
    error = DawnError,
    onError = Color.White
)

private val InnerverseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun InnerverseTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) InnerverseDarkScheme else InnerverseLightScheme
    val extendedColors = if (isDark) {
        InnerverseExtendedColors(
            goldAccent = MutedGold,
            goldText = LuminousGold,
            violetFill = CosmicViolet,
            electricAccent = ElectricPurple,
            celestialAccent = CelestialBlue,
            highContrastVioletText = SoftLavenderHighlight,
            highContrastCelestialText = CelestialMist,
            glassSurface = SurfaceDeepNavy.copy(alpha = 0.86f),
            glassBorder = ElectricPurple.copy(alpha = 0.25f),
            starColor = SoftWhite,
            isDark = true
        )
    } else {
        InnerverseExtendedColors(
            goldAccent = DawnAntiqueGold,
            goldText = DawnAntiqueGold,
            violetFill = DawnCosmicViolet,
            electricAccent = DawnCosmicViolet,
            celestialAccent = DawnCelestialBlue,
            highContrastVioletText = DawnCosmicViolet,
            highContrastCelestialText = DawnCelestialBlue,
            glassSurface = DawnSurface.copy(alpha = 0.92f),
            glassBorder = DawnCosmicViolet.copy(alpha = 0.16f),
            starColor = DawnCosmicViolet,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalInnerverseColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = InnerverseShapes,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    InnerverseTheme(
        themeMode = if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT,
        content = content
    )
}
