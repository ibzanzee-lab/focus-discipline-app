package com.isaacthevibecoder.focusdiscipline

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test

/** Checks what a user sees on Home and in the About section. */
class BrandingTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeShowsLogoNameTaglineAndCredit() {
        rule.onNodeWithTag("brand_logo").assertIsDisplayed()
        rule.onNodeWithText("FOCUS & DISCIPLINE").assertIsDisplayed()
        rule.onNodeWithText("Take control of your time. Become consistent.").assertIsDisplayed()
        rule.onNodeWithText("Built by Isaac the Vibe Coder 🇳🇬").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun profileShowsAboutDetails() {
        rule.onNodeWithTag("tab_profile").performClick()
        rule.onNodeWithText("Focus & Discipline").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(BuildConfig.VERSION_NAME).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Isaac the Vibe Coder 🇳🇬").performScrollTo().assertIsDisplayed()
    }
}
