package com.isaacthevibecoder.focusdiscipline.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Brand colours
val MidnightNavy = Color(0xFF0B1630)
val ChampagneGold = Color(0xFFE3C88F)
val WarmWhite = Color(0xFFFAF7F0)

// A deeper gold for text and icons on light backgrounds, where champagne is too pale to read.
private val DeepGold = Color(0xFF735A22)

val LightColors = lightColorScheme(
    primary = MidnightNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE2F5),
    onPrimaryContainer = MidnightNavy,
    secondary = DeepGold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF5E6C4),
    onSecondaryContainer = Color(0xFF2A1F04),
    tertiary = DeepGold,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF5E6C4),
    onTertiaryContainer = Color(0xFF2A1F04),
    background = WarmWhite,
    onBackground = MidnightNavy,
    surface = WarmWhite,
    onSurface = MidnightNavy,
    surfaceVariant = Color(0xFFEBE6DA),
    onSurfaceVariant = Color(0xFF474B58),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F2E9),
    surfaceContainer = Color(0xFFF2EDE2),
    surfaceContainerHigh = Color(0xFFECE7DB),
    surfaceContainerHighest = Color(0xFFE6E0D3),
    outline = Color(0xFF777983),
    outlineVariant = Color(0xFFD3CDBF),
)

val DarkColors = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = Color(0xFF2A1F04),
    primaryContainer = Color(0xFF4F3F16),
    onPrimaryContainer = Color(0xFFF8E6BC),
    secondary = ChampagneGold,
    onSecondary = Color(0xFF2A1F04),
    secondaryContainer = Color(0xFF4F3F16),
    onSecondaryContainer = Color(0xFFF8E6BC),
    tertiary = ChampagneGold,
    onTertiary = Color(0xFF2A1F04),
    tertiaryContainer = Color(0xFF4F3F16),
    onTertiaryContainer = Color(0xFFF8E6BC),
    background = Color(0xFF081024),
    onBackground = WarmWhite,
    surface = Color(0xFF081024),
    onSurface = WarmWhite,
    surfaceVariant = Color(0xFF253252),
    onSurfaceVariant = Color(0xFFC7C9D4),
    surfaceContainerLowest = Color(0xFF050B1A),
    surfaceContainerLow = Color(0xFF0E1830),
    surfaceContainer = Color(0xFF121D38),
    surfaceContainerHigh = Color(0xFF192544),
    surfaceContainerHighest = Color(0xFF212E50),
    outline = Color(0xFF8D91A3),
    outlineVariant = Color(0xFF343F5E),
)
