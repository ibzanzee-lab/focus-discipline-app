package com.isaacthevibecoder.focusdiscipline

import androidx.test.platform.app.InstrumentationRegistry
import com.isaacthevibecoder.focusdiscipline.data.Commitment
import com.isaacthevibecoder.focusdiscipline.data.MissCause
import com.isaacthevibecoder.focusdiscipline.data.MissReason
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * The cloud build runs this twice, stopping the app completely in between: first to save a
 * task, then to check it is still there. It is skipped in the normal test run.
 */
class RestartTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext
        .applicationContext as FocusDisciplineApplication

    @Test
    fun aPlanSurvivesClosingTheApp(): Unit = runBlocking {
        val step = InstrumentationRegistry.getArguments().getString("restartStep")
        assumeTrue(step != null)

        val title = "Saved before closing"
        if (step == "save") {
            app.database.clearAllTables()
            val today = LocalDate.now()
            val id = app.database.dao().insert(
                Commitment(title = title, startDate = today, createdOn = today),
            )
            app.database.dao().save(
                MissReason(id, today, MissCause.OTHER, title, today.atStartOfDay()),
            )
        } else {
            assertEquals(listOf(title), app.database.dao().allCommitments().map { it.title })
            assertEquals(listOf(title), app.database.dao().allMissReasons().map { it.note })
            app.database.clearAllTables()
        }
    }
}
