package com.isaacthevibecoder.focusdiscipline

import com.isaacthevibecoder.focusdiscipline.data.Commitment
import com.isaacthevibecoder.focusdiscipline.data.Status
import com.isaacthevibecoder.focusdiscipline.domain.Entry
import com.isaacthevibecoder.focusdiscipline.domain.executionOf
import com.isaacthevibecoder.focusdiscipline.domain.nextUp
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExecutionTest {
    private val today = LocalDate.of(2030, 1, 9)

    private fun entry(title: String, status: Status) = Entry(
        Commitment(title = title, startDate = today, createdOn = today),
        today,
        status,
        overdue = false,
        record = null,
    )

    @Test
    fun countsLeaveOutTasksMovedInAdvance() {
        val execution = executionOf(Status.entries.map { entry(it.name, it) })
        assertEquals(1, execution.completed)
        assertEquals(1, execution.missed)
        assertEquals(2, execution.open)
        assertEquals(4, execution.total)
        assertEquals(50, execution.rate)
    }

    @Test
    fun thereIsNoRateUntilSomethingIsFinished() {
        assertNull(executionOf(listOf(entry("a", Status.TODO))).rate)
        assertNull(executionOf(emptyList()).rate)
    }

    @Test
    fun nextUpPutsStartedWorkFirstAndSkipsFinishedWork() {
        val next = nextUp(
            listOf(
                entry("done", Status.COMPLETED),
                entry("first", Status.TODO),
                entry("started", Status.IN_PROGRESS),
                entry("missed", Status.MISSED),
                entry("second", Status.TODO),
                entry("third", Status.TODO),
            ),
        )
        assertEquals(listOf("started", "first", "second"), next.map { it.commitment.title })
    }
}
