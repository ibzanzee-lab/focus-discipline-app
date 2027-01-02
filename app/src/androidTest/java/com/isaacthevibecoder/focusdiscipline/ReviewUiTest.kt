package com.isaacthevibecoder.focusdiscipline

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.isaacthevibecoder.focusdiscipline.data.Commitment
import com.isaacthevibecoder.focusdiscipline.data.DayRecord
import com.isaacthevibecoder.focusdiscipline.data.MissCause
import com.isaacthevibecoder.focusdiscipline.data.Status
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Uses the daily review the way a person would. */
class ReviewUiTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val app = InstrumentationRegistry.getInstrumentation().targetContext
        .applicationContext as FocusDisciplineApplication
    private val today = LocalDate.now()

    @Before
    fun addSomePlans(): Unit = runBlocking {
        app.database.clearAllTables()
        val dao = app.database.dao()
        fun task(title: String, date: LocalDate = today) =
            Commitment(title = title, startDate = date, createdOn = date)

        dao.save(DayRecord(dao.insert(task("Morning run")), today, Status.COMPLETED))
        dao.save(DayRecord(dao.insert(task("Call the bank")), today, Status.MISSED))
        dao.insert(task("Write essay"))
        dao.insert(task("Laundry", today.minusDays(1)))
    }

    @After
    fun clear() = app.database.clearAllTables()

    @Test
    fun todayShowsWhatWasDoneAndWhatWasMissed() {
        openReview()

        waitFor("total_${R.string.status_completed}", "1")
        waitFor("total_${R.string.status_missed}", "1")
        waitFor("total_${R.string.open_word}", "1")
        waitFor("missed_Call the bank", "No reason recorded")
        waitFor("done_Morning run", "Morning run")
        rule.onNodeWithTag("brand_logo").assertIsDisplayed()
    }

    @Test
    fun aReasonIsSavedAndCanBeChanged() {
        openReview()
        explain("Call the bank")
        rule.onNodeWithTag("save_reason").assertIsNotEnabled()
        rule.onNodeWithTag("cause_URGENT").performClick()
        rule.onNodeWithTag("reason_note").performTextInput("Family errand")
        // The keyboard is sliding in and can move the dialog, so use the button's click action.
        rule.onNodeWithTag("save_reason").performSemanticsAction(SemanticsActions.OnClick)

        waitFor("missed_Call the bank", "Reason: Something urgent")
        waitFor("missed_Call the bank", "Family errand")

        rule.activityRule.scenario.recreate()
        waitFor("missed_Call the bank", "Reason: Something urgent")
        rule.onNodeWithTag("close_review").performClick()
        openReview()
        waitFor("missed_Call the bank", "Family errand")

        explain("Call the bank")
        rule.onNodeWithTag("cause_FORGOT").performClick()
        rule.onNodeWithTag("save_reason").performClick()
        waitFor("missed_Call the bank", "Reason: Forgot")

        val saved = runBlocking { app.database.dao().allMissReasons() }.single()
        assertEquals(MissCause.FORGOT, saved.cause)
        assertEquals("Family errand", saved.note)
        assertEquals(today, saved.date)
    }

    @Test
    fun earlierDaysCanBeReviewedButNotLaterOnes() {
        openReview()
        waitFor("missed_Call the bank", "Call the bank")
        rule.onNodeWithTag("review_next").assertIsNotEnabled()

        rule.onNodeWithTag("review_previous").performClick()
        waitFor("missed_Laundry", "Laundry")
        rule.waitUntil(TIMEOUT) {
            rule.onAllNodes(hasTestTag("done_Morning run")).fetchSemanticsNodes().isEmpty()
        }

        rule.onNodeWithTag("review_next").assertIsEnabled().performClick()
        waitFor("missed_Call the bank", "Call the bank")
    }

    @Test
    fun leavingTheReviewNeverTrapsTheUser() {
        openReview()
        rule.onNodeWithTag("close_review").performClick()
        rule.onNodeWithTag("screen_home").assertIsDisplayed()

        openReview()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithTag("screen_home").assertIsDisplayed()

        openReview()
        rule.onNodeWithTag("tab_home").performClick()
        rule.onNodeWithTag("screen_home").assertIsDisplayed()

        openReview()
        rule.onNodeWithTag("tab_planner").performClick()
        rule.onNodeWithTag("screen_planner").assertIsDisplayed()
        rule.onNodeWithTag("tab_home").performClick()
        rule.onNodeWithTag("screen_home").assertIsDisplayed()
    }

    private fun openReview() {
        rule.waitUntil(TIMEOUT) {
            rule.onAllNodes(hasTestTag("open_review")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("open_review").performScrollTo().performClick()
        rule.onNodeWithTag("screen_review").assertIsDisplayed()
    }

    private fun explain(title: String) {
        waitFor("missed_$title", title)
        rule.onNodeWithTag("explain_$title").performScrollTo().performClick()
    }

    private fun waitFor(tag: String, text: String) {
        val node = hasTestTag(tag) and hasText(text)
        rule.waitUntil(TIMEOUT) { rule.onAllNodes(node).fetchSemanticsNodes().isNotEmpty() }
    }

    private companion object {
        const val TIMEOUT = 10_000L
    }
}
