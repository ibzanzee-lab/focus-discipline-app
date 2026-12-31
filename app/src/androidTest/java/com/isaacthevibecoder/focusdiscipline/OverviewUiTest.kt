package com.isaacthevibecoder.focusdiscipline

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.isaacthevibecoder.focusdiscipline.data.Commitment
import com.isaacthevibecoder.focusdiscipline.data.DayRecord
import com.isaacthevibecoder.focusdiscipline.data.Status
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Home and Progress show figures taken from the saved plans. */
class OverviewUiTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val app = InstrumentationRegistry.getInstrumentation().targetContext
        .applicationContext as FocusDisciplineApplication
    private val today = LocalDate.now()

    @Before
    fun startEmpty() = app.database.clearAllTables()

    @After
    fun clear() = app.database.clearAllTables()

    @Test
    fun homeAndProgressFollowThePlanner() {
        waitFor("No commitments set")

        val run = add("Run")
        add("Read")
        finish(run, Status.COMPLETED)
        waitForTag("today_count", "1/2")

        rule.onNodeWithTag("tab_progress").performClick()
        waitForTag("week_rate", "100%")

        finish(add("Call"), Status.MISSED)
        waitForTag("week_rate", "50%")

        rule.onNodeWithTag("tab_home").performClick()
        rule.onNodeWithTag("open_planner").performScrollTo().performClick()
        rule.onNodeWithTag("screen_planner").assertIsDisplayed()
    }

    private fun add(title: String): Long = runBlocking {
        app.database.dao().insert(
            Commitment(title = title, startDate = today, createdOn = today),
        )
    }

    private fun finish(id: Long, status: Status) = runBlocking {
        app.database.dao().save(DayRecord(id, today, status))
    }

    private fun waitFor(text: String) {
        rule.waitUntil(10_000) {
            rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForTag(tag: String, text: String) {
        val node = hasTestTag(tag) and hasText(text)
        rule.waitUntil(10_000) {
            rule.onAllNodes(node, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
