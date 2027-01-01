package com.isaacthevibecoder.focusdiscipline

import com.isaacthevibecoder.focusdiscipline.data.Commitment
import com.isaacthevibecoder.focusdiscipline.data.MissCause
import com.isaacthevibecoder.focusdiscipline.data.MissReason
import com.isaacthevibecoder.focusdiscipline.data.Status
import com.isaacthevibecoder.focusdiscipline.domain.Entry
import com.isaacthevibecoder.focusdiscipline.domain.NOTE_LIMIT
import com.isaacthevibecoder.focusdiscipline.domain.cleanNote
import com.isaacthevibecoder.focusdiscipline.domain.executionOf
import com.isaacthevibecoder.focusdiscipline.domain.reviewOf
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewTest {
    private val today = LocalDate.of(2030, 1, 9)

    private fun entry(id: Long, status: Status) = Entry(
        Commitment(id = id, title = status.name, startDate = today, createdOn = today),
        today,
        status,
        overdue = false,
        record = null,
    )

    private fun reason(id: Long, date: LocalDate = today) =
        MissReason(id, date, MissCause.FORGOT, recordedAt = date.atTime(20, 0))

    private val entries = Status.entries.mapIndexed { index, status -> entry(index + 1L, status) }

    @Test
    fun aDayIsSplitIntoDoneMissedOpenAndMoved() {
        val review = reviewOf(today, entries, emptyList())

        assertEquals(listOf("COMPLETED"), review.completed.map { it.commitment.title })
        assertEquals(listOf("MISSED"), review.missed.map { it.entry.commitment.title })
        assertEquals(listOf("TODO", "IN_PROGRESS"), review.open.map { it.commitment.title })
        assertEquals(listOf("RESCHEDULED"), review.moved.map { it.commitment.title })
        assertEquals(executionOf(entries), review.execution)
    }

    @Test
    fun aReasonBelongsToOneTaskOnOneDay() {
        val missed = listOf(entry(1, Status.MISSED), entry(2, Status.MISSED))
        val reasons = listOf(reason(1), reason(2, today.minusDays(1)))

        val review = reviewOf(today, missed, reasons)

        assertEquals(MissCause.FORGOT, review.missed[0].reason?.cause)
        assertNull(review.missed[1].reason)
    }

    @Test
    fun aDayWithNothingPlannedIsEmpty() {
        assertTrue(reviewOf(today, emptyList(), listOf(reason(1))).isEmpty)
    }

    @Test
    fun notesAreTidiedAndKeptShort() {
        assertEquals("Bus was late", cleanNote("  Bus was late \n"))
        assertEquals(NOTE_LIMIT, cleanNote("a".repeat(NOTE_LIMIT + 50)).length)
    }
}
