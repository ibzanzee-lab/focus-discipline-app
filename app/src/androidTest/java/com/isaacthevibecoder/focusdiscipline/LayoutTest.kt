package com.isaacthevibecoder.focusdiscipline

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.isaacthevibecoder.focusdiscipline.data.Commitment
import com.isaacthevibecoder.focusdiscipline.data.DayRecord
import com.isaacthevibecoder.focusdiscipline.data.Priority
import com.isaacthevibecoder.focusdiscipline.data.Status
import com.isaacthevibecoder.focusdiscipline.ui.navigation.Destination
import com.isaacthevibecoder.focusdiscipline.ui.navigation.FdxApp
import com.isaacthevibecoder.focusdiscipline.ui.theme.FdxTheme
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Checks every tab for alignment on the shared grid and for clipped text, in both themes,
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
        dao.save(DayRecord(dao.insert(task("Call the bank")), today, Status.MISSED))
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

    private fun checkEveryTab(dark: Boolean, textScale: Float) {
        rule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, textScale)) {
                FdxTheme(darkTheme = dark) { FdxApp() }
            }
        }

        val titleTops = mutableListOf<Dp>()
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
            rule.waitForIdle()

            val width = rule.onRoot().getBoundsInRoot().right
            val title = rule.onNodeWithTag("screen_title", useUnmergedTree = true)
                .getBoundsInRoot()
            assertClose("$tab: title left edge", 20.dp, title.left)
            titleTops += title.top

            val panels = rule.onAllNodes(isBox, useUnmergedTree = true)
            repeat(panels.fetchSemanticsNodes().size) { index ->
                val panel = panels[index].getBoundsInRoot()
                assertClose("$tab: panel $index left edge", 20.dp, panel.left)
                assertClose("$tab: panel $index right edge", width - 20.dp, panel.right)
            }

            assertNoClippedText(tab)
        }
        titleTops.forEach { assertClose("titles sit at one height", titleTops.first(), it) }
    }

    private fun assertNoClippedText(tab: String) {
        val texts = rule.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertTrue("$tab has no text", texts.isNotEmpty())
        texts.forEach { node ->
            val results = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            val label = node.config.getOrNull(SemanticsProperties.Text)?.joinToString()
            results.forEach {
                assertTrue("$tab: \"$label\" does not fit", !it.hasVisualOverflow)
            }
        }
    }

    private val isBox = SemanticsMatcher("is a panel or task card") {
        val tag = it.config.getOrNull(SemanticsProperties.TestTag).orEmpty()
        tag == "panel" || tag.startsWith("entry_")
    }

    private fun hasTag(tag: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.TestTag, tag)

    private fun count(matcher: SemanticsMatcher) =
        rule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().size

    private fun assertClose(what: String, expected: Dp, actual: Dp) =
        assertEquals(what, expected.value, actual.value, 1f)
}
