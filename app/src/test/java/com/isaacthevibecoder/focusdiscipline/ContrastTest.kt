package com.isaacthevibecoder.focusdiscipline

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.isaacthevibecoder.focusdiscipline.ui.theme.DarkColors
import com.isaacthevibecoder.focusdiscipline.ui.theme.LightColors
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks that text stays readable: at least 4.5 to 1 contrast (the WCAG AA level). */
class ContrastTest {
    @Test
    fun lightThemeTextIsReadable() = assertReadable("light", LightColors)

    @Test
    fun darkThemeTextIsReadable() = assertReadable("dark", DarkColors)

    private fun assertReadable(theme: String, c: ColorScheme) {
        val pairs = mapOf(
            "text on background" to (c.onBackground to c.background),
            "muted text on background" to (c.onSurfaceVariant to c.surface),
            "app name on background" to (c.primary to c.background),
            "gold tagline on background" to (c.secondary to c.background),
            "text on card" to (c.onSurface to c.surfaceContainerHighest),
            "gold title on card" to (c.secondary to c.surfaceContainerHighest),
            "text on button" to (c.onPrimary to c.primary),
            "selected tab icon" to (c.onSecondaryContainer to c.secondaryContainer),
            "tab label" to (c.onSurfaceVariant to c.surfaceContainer),
        )
        pairs.forEach { (name, colours) ->
            val ratio = contrast(colours.first, colours.second)
            assertTrue("$theme: $name is only $ratio", ratio >= 4.5f)
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val first = a.luminance() + 0.05f
        val second = b.luminance() + 0.05f
        return maxOf(first, second) / minOf(first, second)
    }
}
