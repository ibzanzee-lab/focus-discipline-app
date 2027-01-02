package com.isaacthevibecoder.focusdiscipline

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.isaacthevibecoder.focusdiscipline.domain.weekOf
import com.isaacthevibecoder.focusdiscipline.ui.planner.formatDate
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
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
            press("type_SCHEDULED")
            press("repeat_DAILY")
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
        press("save_task")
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
        press("save_task")
    }

    /**
     * Presses a form button through its click action. Typing opens the keyboard, which slides in
     * and moves the form, so a tap aimed at a spot on screen can miss. The empty-name test
     * still taps Save on screen, before the keyboard opens.
     */
    private fun press(tag: String) {
        rule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun waitForCard(title: String, text: String) {
        val card = hasTestTag("entry_$title") and hasText(text, substring = true)
        try {
            rule.waitUntil(TIMEOUT) { rule.onAllNodes(card).fetchSemanticsNodes().isNotEmpty() }
        } catch (timeout: Throwable) {
            // Say what was there instead, so a failure in the cloud build can be understood.
            val saved = runBlocking { app.database.dao().allCommitments() }.map { it.title }
            throw AssertionError(
                "No card \"$title\" showing \"$text\". Saved: $saved. On screen: ${onScreen()}",
                timeout,
            )
        }
    }

    private fun onScreen(): String = rule
        .onAllNodes(SemanticsMatcher("anything") { true }, useUnmergedTree = true)
        .fetchSemanticsNodes()
        .mapNotNull { node ->
            val tag = node.config.getOrNull(SemanticsProperties.TestTag)
            val words = node.config.getOrNull(SemanticsProperties.Text)?.joinToString()
            val typed = node.config.getOrNull(SemanticsProperties.EditableText)?.text
            listOfNotNull(tag, words, typed).joinToString("=").ifEmpty { null }
        }
        .joinToString(" | ")

    private fun waitForDate(date: LocalDate) {
        val label = hasText(formatDate(date))
        rule.waitUntil(TIMEOUT) { rule.onAllNodes(label).fetchSemanticsNodes().isNotEmpty() }
    }

    private companion object {
        const val TIMEOUT = 10_000L
    }
}
