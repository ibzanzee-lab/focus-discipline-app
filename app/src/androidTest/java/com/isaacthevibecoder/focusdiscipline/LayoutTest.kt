package com.isaacthevibecoder.focusdiscipline

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.isaacthevibecoder.focusdiscipline.data.Commitment
import com.isaacthevibecoder.focusdiscipline.data.DayRecord
import com.isaacthevibecoder.focusdiscipline.data.MissCause
import com.isaacthevibecoder.focusdiscipline.data.MissReason
import com.isaacthevibecoder.focusdiscipline.data.Priority
import com.isaacthevibecoder.focusdiscipline.data.Status
import com.isaacthevibecoder.focusdiscipline.ui.navigation.Destination
import com.isaacthevibecoder.focusdiscipline.ui.navigation.FdxApp
import com.isaacthevibecoder.focusdiscipline.ui.theme.FdxTheme
import java.time.LocalDate
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Checks every tab and the daily review for alignment and clipped text, in both themes,
 * with the phone's normal text size and a larger one.
 */
class LayoutTest {
    @get:Rule
    val rule = createComposeRule()

    private val app = InstrumentationRegistry.getInstrumentation().targetContext
        .applicationContext as FocusDisciplineApplication

    @Before
    fun addSomePlans(): Unit = runBlocking {
        app.database.clearAllTables()
        val today = LocalDate.now()
        fun task(title: String, priority: Priority = Priority.MEDIUM) =
            Commitment(title = title, startDate = today, createdOn = today, priority = priority)

        val dao = app.database.dao()
        dao.save(DayRecord(dao.insert(task("Morning run")), today, Status.COMPLETED))
        val bank = dao.insert(task("Call the bank"))
        dao.save(DayRecord(bank, today, Status.MISSED))
        val note = "The branch closed early, so I will go first thing tomorrow morning."
        dao.save(MissReason(bank, today, MissCause.URGENT, note, today.atTime(20, 0)))
        dao.insert(task("Finish the statistics assignment and submit it", Priority.HIGH))
    }

    @After
    fun clear() = app.database.clearAllTables()

    @Test
    fun light() = checkEveryTab(dark = false, textScale = 1f)

    @Test
    fun dark() = checkEveryTab(dark = true, textScale = 1f)

    @Test
    fun lightWithLargeText() = checkEveryTab(dark = false, textScale = 1.3f)

    @Test
    fun darkWithLargeText() = checkEveryTab(dark = true, textScale = 1.3f)

    @Test
    fun theTextCheckCatchesClippedTextOnly() {
        rule.setContent {
            Column {
                Text("Fits")
                Text("A long line that cannot fit", maxLines = 1, modifier = Modifier.width(40.dp))
            }
        }

        val found = textProblems(screenWidth = Int.MAX_VALUE)

        assertEquals(found.toString(), 1, found.size)
        assertTrue(found.single(), found.single().startsWith("\"A long line"))
    }

    private fun checkEveryTab(dark: Boolean, textScale: Float) {
        rule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, textScale)) {
                FdxTheme(darkTheme = dark) { FdxApp() }
            }
        }

        // Everything wrong is collected, so one run shows the whole picture.
        val problems = mutableListOf<String>()
        fun check(what: String, expected: Dp, actual: Dp) {
            if (abs(expected.value - actual.value) > 1f) {
                problems += "$what is $actual, not $expected"
            }
        }

        var firstTitleTop: Dp? = null
        fun checkScreen(name: String) {
            rule.waitForIdle()
            val width = rule.onRoot().getBoundsInRoot().right
            val title = rule.onNodeWithTag("screen_title", useUnmergedTree = true)
                .getBoundsInRoot()
            check("$name: title left edge", 20.dp, title.left)
            check("$name: title height on screen", firstTitleTop ?: title.top, title.top)
            firstTitleTop = firstTitleTop ?: title.top

            val panels = rule.onAllNodes(isBox, useUnmergedTree = true)
            repeat(panels.fetchSemanticsNodes().size) { index ->
                // Unclipped, so a panel below the fold is measured too.
                val panel = panels[index].getUnclippedBoundsInRoot()
                check("$name: panel $index left edge", 20.dp, panel.left)
                check("$name: panel $index right edge", width - 20.dp, panel.right)
            }

            val screenWidth = rule.onRoot().fetchSemanticsNode().size.width
            problems += textProblems(screenWidth).map { "$name: $it" }
        }

        Destination.entries.forEach { destination ->
            val tab = destination.route
            rule.onNodeWithTag("tab_$tab").performClick()
            // Saved plans arrive a moment after the screen opens.
            val loaded = when (tab) {
                "home" -> "today_count"
                "planner" -> "entry_Finish the statistics assignment and submit it"
                "progress" -> "week_rate"
                else -> null
            }
            if (loaded != null) rule.waitUntil(10_000) { count(hasTag(loaded)) >= 1 }
            checkScreen(tab)
        }

        rule.onNodeWithTag("tab_home").performClick()
        rule.onNodeWithTag("open_review").performScrollTo().performClick()
        rule.waitUntil(10_000) { count(hasTag("missed_Call the bank")) >= 1 }
        checkScreen("review")
        assertEquals("", problems.joinToString("\n"))
    }

    /** Text that is cut off, spills out of its space, or has a word split over two lines. */
    private fun textProblems(screenWidth: Int): List<String> {
        val texts = rule.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertTrue("there is no text on screen", texts.isNotEmpty())

        return texts.flatMap { node ->
            val results = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            results.mapNotNull { layout ->
                val text = layout.layoutInput.text.text
                val lines = 0 until layout.lineCount
                val widest = lines.maxOfOrNull {
                    layout.getLineRight(it) - layout.getLineLeft(it)
                } ?: 0f
                val fault = when {
                    layout.multiParagraph.didExceedMaxLines ||
                        lines.any { layout.isLineEllipsized(it) } -> "is cut short"
                    widest > node.size.width + 1 ->
                        "is $widest wide in a space of ${node.size.width}"
                    layout.multiParagraph.height > node.size.height + 1 ->
                        "is taller than its space"
                    lines.drop(1).any { splitsWord(text, layout.getLineStart(it)) } ->
                        "splits a word"
                    node.positionInRoot.x + node.size.width > screenWidth.toFloat() + 1 ->
                        "runs off the screen"
                    else -> null
                }
                fault?.let { "\"$text\" $it" }
            }
        }
    }

    private fun splitsWord(text: String, at: Int) =
        at > 0 && at < text.length && text[at - 1].isLetterOrDigit() && text[at].isLetterOrDigit()

    private val isBox = SemanticsMatcher("is a panel or task card") {
        val tag = it.config.getOrNull(SemanticsProperties.TestTag).orEmpty()
        tag == "panel" || tag.startsWith("entry_")
    }

    private fun hasTag(tag: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.TestTag, tag)

    private fun count(matcher: SemanticsMatcher) =
        rule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().size
}
