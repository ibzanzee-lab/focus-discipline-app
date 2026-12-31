package com.isaacthevibecoder.focusdiscipline.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// The four FDX colours.
val Burgundy = Color(0xFF850D22)
val Crimson = Color(0xFFE51D3B)
val WarmWhite = Color(0xFFFFF9F5)
val Charcoal = Color(0xFF242124)

val LightColors = lightColorScheme(
    primary = Burgundy,
    onPrimary = WarmWhite,
    primaryContainer = Burgundy,
    onPrimaryContainer = WarmWhite,
    inversePrimary = Color(0xFFFFB3B8),
    secondary = Color(0xFF6B5D61),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF7E1E2),
    onSecondaryContainer = Color(0xFF5C0917),
    tertiary = Crimson,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFBE0E3),
    onTertiaryContainer = Color(0xFF5C0917),
    // Crimson is a little too pale for small text on warm white, so errors are deeper.
    error = Color(0xFFB80F2B),
    onError = Color.White,
    errorContainer = Color(0xFFFBE0E3),
    onErrorContainer = Color(0xFF7A0A1D),
    background = WarmWhite,
    onBackground = Charcoal,
    surface = WarmWhite,
    onSurface = Charcoal,
    surfaceVariant = Color(0xFFF3EAE7),
    onSurfaceVariant = Color(0xFF61575A),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFF3EAE7),
    outline = Color(0xFF8A7D81),
    outlineVariant = Color(0xFFE6D9D6),
)

/** Charcoal surfaces with a burgundy undertone, lifted enough not to look black. */
val DarkColors = darkColorScheme(
    primary = Color(0xFFFF8E98),
    onPrimary = Color(0xFF45030F),
    primaryContainer = Burgundy,
    onPrimaryContainer = WarmWhite,
    inversePrimary = Burgundy,
    secondary = Color(0xFFCDBFC3),
    onSecondary = Color(0xFF33292C),
    secondaryContainer = Color(0xFF4C1F29),
    onSecondaryContainer = Color(0xFFFFDADC),
    tertiary = Crimson,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF4C1F29),
    onTertiaryContainer = Color(0xFFFFDADC),
    error = Color(0xFFFF8E98),
    onError = Color(0xFF45030F),
    errorContainer = Color(0xFF4C1F29),
    onErrorContainer = Color(0xFFFFDADC),
    background = Color(0xFF1B1518),
    onBackground = WarmWhite,
    surface = Color(0xFF1B1518),
    onSurface = WarmWhite,
    surfaceVariant = Color(0xFF362C30),
    onSurfaceVariant = Color(0xFFCDBFC3),
    surfaceContainerLowest = Color(0xFF151013),
    surfaceContainerLow = Color(0xFF261E22),
    surfaceContainer = Color(0xFF261E22),
    surfaceContainerHigh = Color(0xFF2E2529),
    surfaceContainerHighest = Color(0xFF362C30),
    outline = Color(0xFF9B8C91),
    outlineVariant = Color(0xFF45373C),
)
