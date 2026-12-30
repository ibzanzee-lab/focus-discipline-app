package com.isaacthevibecoder.focusdiscipline

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.isaacthevibecoder.focusdiscipline.domain.weekOf
import com.isaacthevibecoder.focusdiscipline.ui.planner.formatDate
import java.time.LocalDate
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Uses the planner the way a person would. */
class PlannerUiTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val app = InstrumentationRegistry.getInstrumentation().targetContext
        .applicationContext as FocusDisciplineApplication
    private val today = LocalDate.now()

    @Before
    fun startWithAnEmptyPlanner() {
        app.database.clearAllTables()
        rule.onNodeWithTag("tab_planner").performClick()
    }

    @Test
    fun aTickedTaskStaysAfterTheScreenIsRebuilt() {
        addTask("Read a chapter")
        waitForCard("Read a chapter", "To do")

        rule.onNodeWithTag("check_Read a chapter").performClick()
        waitForCard("Read a chapter", "Completed")

        rule.activityRule.scenario.recreate()
        waitForCard("Read a chapter", "Completed")
    }

    @Test
    fun aDailyScheduledTaskAppearsTomorrow() {
        addTask("Morning run") {
            rule.onNodeWithTag("type_SCHEDULED").performScrollTo().performClick()
            rule.onNodeWithTag("repeat_DAILY").performScrollTo().performClick()
        }
        waitForCard("Morning run", "9:00")

        rule.onNodeWithTag("next_period").performClick()
        waitForDate(today.plusDays(1))
        waitForCard("Morning run", "Daily")
    }

    @Test
    fun aMissedTaskCanBeRescheduledAndStaysInHistory() {
        rule.onNodeWithTag("previous_period").performClick()
        waitForDate(today.minusDays(1))
        addTask("Workout")
        waitForCard("Workout", "Missed")

        rule.onNodeWithTag("entry_Workout").performClick()
        rule.onNodeWithTag("action_RESCHEDULE").performScrollTo().performClick()
        rule.onNodeWithTag("move_tomorrow").performClick()
        rule.onNodeWithTag("confirm_move").performClick()
        waitForCard("Workout", "Moved to")
        waitForCard("Workout", "Missed")

        rule.onNodeWithTag("next_period").performClick()
        waitForDate(today)
        rule.onNodeWithTag("next_period").performClick()
        waitForDate(today.plusDays(1))
        waitForCard("Workout", "Moved from")
        waitForCard("Workout", "To do")
    }

    @Test
    fun theWeekViewShowsSevenDays() {
        addTask("Group study")
        rule.onNodeWithTag("mode_week").performClick()

        weekOf(today).forEach { day ->
            val tag = "day_${day.toEpochDay()}"
            rule.waitUntil(TIMEOUT) {
                runCatching {
                    rule.onNodeWithTag("planner_list").performScrollToNode(hasTestTag(tag))
                }.isSuccess
            }
            rule.onNodeWithTag(tag).assertIsDisplayed()
        }
        rule.onNodeWithTag("planner_list")
            .performScrollToNode(hasTestTag("entry_Group study"))
        rule.onNodeWithTag("entry_Group study").assertIsDisplayed()
    }

    @Test
    fun aTaskNeedsANameAndCanBeDeleted() {
        rule.onNodeWithTag("add_task").performClick()
        rule.onNodeWithTag("save_task").performScrollTo().performClick()
        rule.onNodeWithText("Give your task a name.").performScrollTo().assertIsDisplayed()

        rule.onNodeWithTag("field_title").performScrollTo().performTextInput("Old idea")
        rule.onNodeWithTag("save_task").performScrollTo().performClick()
        waitForCard("Old idea", "To do")

        rule.onNodeWithTag("entry_Old idea").performClick()
        rule.onNodeWithTag("action_DELETE").performScrollTo().performClick()
        rule.onNodeWithTag("confirm_delete").performClick()
        rule.waitUntil(TIMEOUT) {
            rule.onAllNodes(hasTestTag("entry_Old idea")).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun addTask(title: String, fillIn: () -> Unit = {}) {
        rule.onNodeWithTag("add_task").performClick()
        rule.onNodeWithTag("field_title").performTextInput(title)
        fillIn()
        rule.onNodeWithTag("save_task").performScrollTo().performClick()
    }

    private fun waitForCard(title: String, text: String) {
        val card = hasTestTag("entry_$title") and hasText(text, substring = true)
        rule.waitUntil(TIMEOUT) { rule.onAllNodes(card).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun waitForDate(date: LocalDate) {
        val label = hasText(formatDate(date))
        rule.waitUntil(TIMEOUT) { rule.onAllNodes(label).fetchSemanticsNodes().isNotEmpty() }
    }

    private companion object {
        const val TIMEOUT = 10_000L
    }
}
