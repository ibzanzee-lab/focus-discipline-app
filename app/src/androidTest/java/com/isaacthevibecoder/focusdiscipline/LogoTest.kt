package com.isaacthevibecoder.focusdiscipline

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.isaacthevibecoder.focusdiscipline.ui.components.BrandHeader
import com.isaacthevibecoder.focusdiscipline.ui.theme.ChampagneGold
import com.isaacthevibecoder.focusdiscipline.ui.theme.FocusDisciplineTheme
import com.isaacthevibecoder.focusdiscipline.ui.theme.WarmWhite
import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Reads the pixels on screen to make sure the logo artwork is really drawn. */
class LogoTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun logoIsDrawnInLightTheme() = assertLogoDrawn(darkTheme = false)

    @Test
    fun logoIsDrawnInDarkTheme() = assertLogoDrawn(darkTheme = true)

    private fun assertLogoDrawn(darkTheme: Boolean) {
        rule.setContent {
            FocusDisciplineTheme(darkTheme = darkTheme) { BrandHeader() }
        }
        val pixels = rule.onNodeWithTag("brand_logo").captureToImage().toPixelMap()

        var white = 0
        var gold = 0
        for (x in 0 until pixels.width) {
            for (y in 0 until pixels.height) {
                // Look inside the circle only, leaving out the gold border.
                val fromCentre = hypot(x - pixels.width / 2f, y - pixels.height / 2f)
                if (fromCentre > pixels.width * 0.45f) continue
                if (pixels[x, y].isCloseTo(WarmWhite)) white++
                if (pixels[x, y].isCloseTo(ChampagneGold)) gold++
            }
        }
        assertTrue("arrow and check are missing: $white pixels", white > 100)
        assertTrue("target rings are missing: $gold pixels", gold > 100)
    }

    private fun Color.isCloseTo(other: Color) =
        abs(red - other.red) < 0.02f &&
            abs(green - other.green) < 0.02f &&
            abs(blue - other.blue) < 0.02f
}
