package com.isaacthevibecoder.focusdiscipline.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/** Follows the phone's light or dark setting automatically. */
@Composable
fun FdxTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = FdxTypography,
        shapes = FdxShapes,
        content = content,
    )
}
