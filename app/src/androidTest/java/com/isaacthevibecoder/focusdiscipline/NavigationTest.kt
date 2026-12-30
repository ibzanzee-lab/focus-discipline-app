package com.isaacthevibecoder.focusdiscipline

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.isaacthevibecoder.focusdiscipline.ui.navigation.Destination
import org.junit.Rule
import org.junit.Test

/** Runs on a real Android system: opens the app and visits every tab. */
class NavigationTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun everyTabOpensItsScreen() {
        Destination.entries.forEach { destination ->
            rule.onNodeWithTag("tab_${destination.route}").performClick()
            rule.onNodeWithTag("screen_${destination.route}").assertIsDisplayed()
        }
    }
}
