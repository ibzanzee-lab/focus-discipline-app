package com.isaacthevibecoder.focusdiscipline

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.isaacthevibecoder.focusdiscipline.ui.navigation.Destination
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The FDX identity as a person meets it. */
class BrandingTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun theAppIsCalledFdx() {
        val label = context.packageManager.getApplicationLabel(context.applicationInfo)
        assertEquals("FDX", label.toString())
    }

    @Test
    fun homeShowsTheFullLogo() {
        rule.onNodeWithTag("brand_logo")
            .assertIsDisplayed()
            .assertContentDescriptionEquals("FDX, Focus & Discipline")
    }

    @Test
    fun everyTabShowsTheLogoAndNoCreatorCredit() {
        Destination.entries.forEach { destination ->
            rule.onNodeWithTag("tab_${destination.route}").performClick()
            rule.onNodeWithTag("brand_logo").assertIsDisplayed()
            listOf("Isaac", "Vibe", "Built by", "Created by").forEach { word ->
                rule.onAllNodesWithText(word, substring = true, ignoreCase = true)
                    .assertCountEquals(0)
            }
        }
    }

    @Test
    fun profileShowsAboutDetails() {
        rule.onNodeWithTag("tab_profile").performClick()
        listOf(
            "FDX · Focus & Discipline",
            "Focus. Discipline. Execution.",
            BuildConfig.VERSION_NAME,
        ).forEach { rule.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
    }

    @Test
    fun theLauncherIconUsesTheBrandColours() {
        val icon = context.packageManager.getApplicationIcon(context.applicationInfo)
        val bitmap = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        icon.setBounds(0, 0, 192, 192)
        icon.draw(Canvas(bitmap))

        fun count(colour: Int): Int {
            var found = 0
            for (x in 0 until bitmap.width) {
                for (y in 0 until bitmap.height) {
                    val pixel = bitmap.getPixel(x, y)
                    if (Color.alpha(pixel) > 250 &&
                        abs(Color.red(pixel) - Color.red(colour)) < 6 &&
                        abs(Color.green(pixel) - Color.green(colour)) < 6 &&
                        abs(Color.blue(pixel) - Color.blue(colour)) < 6
                    ) {
                        found++
                    }
                }
            }
            return found
        }

        assertTrue("burgundy background", count(Color.parseColor("#850D22")) > 8_000)
        assertTrue("upper stroke", count(Color.parseColor("#FFF9F5")) > 600)
        assertTrue("leading stroke", count(Color.parseColor("#E51D3B")) > 600)
    }
}
