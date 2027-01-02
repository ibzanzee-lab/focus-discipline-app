package com.fdxdiscipline.app

import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.fdxdiscipline.app.ui.components.FdxLogo
import com.fdxdiscipline.app.ui.theme.Burgundy
import com.fdxdiscipline.app.ui.theme.Charcoal
import com.fdxdiscipline.app.ui.theme.Crimson
import com.fdxdiscipline.app.ui.theme.FdxTheme
import com.fdxdiscipline.app.ui.theme.WarmWhite
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Reads the pixels on screen to make sure the logo is drawn in the right colours. */
class LogoTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun fullLogoInLightTheme() = assertLogo(full = true, dark = false)

    @Test
    fun fullLogoInDarkTheme() = assertLogo(full = true, dark = true)

    @Test
    fun compactLogoInLightTheme() = assertLogo(full = false, dark = false)

    @Test
    fun compactLogoInDarkTheme() = assertLogo(full = false, dark = true)

    private fun assertLogo(full: Boolean, dark: Boolean) {
        rule.setContent {
            FdxTheme(darkTheme = dark) { Surface { FdxLogo(full = full) } }
        }
        val pixels = rule.onNodeWithTag("brand_logo").captureToImage().toPixelMap()

        fun count(colour: Color): Int {
            var found = 0
            for (x in 0 until pixels.width) {
                for (y in 0 until pixels.height) {
                    val pixel = pixels[x, y]
                    if (abs(pixel.red - colour.red) < 0.02f &&
                        abs(pixel.green - colour.green) < 0.02f &&
                        abs(pixel.blue - colour.blue) < 0.02f
                    ) {
                        found++
                    }
                }
            }
            return found
        }

        assertTrue("leading stroke", count(Crimson) > 100)
        assertTrue("upper stroke", count(if (dark) WarmWhite else Burgundy) > 100)
        assertTrue("letters", count(if (dark) WarmWhite else Charcoal) > 200)
    }
}
