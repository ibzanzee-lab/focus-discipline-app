package com.isaacthevibecoder.focusdiscipline

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.isaacthevibecoder.focusdiscipline.data.Commitment
import com.isaacthevibecoder.focusdiscipline.data.DayRecord
import com.isaacthevibecoder.focusdiscipline.data.MissCause
import com.isaacthevibecoder.focusdiscipline.data.PlannerDatabase
import com.isaacthevibecoder.focusdiscipline.data.PlannerRepository
import com.isaacthevibecoder.focusdiscipline.data.ReminderSync
import com.isaacthevibecoder.focusdiscipline.data.Repeat
import com.isaacthevibecoder.focusdiscipline.data.Status
import com.isaacthevibecoder.focusdiscipline.domain.Entry
import com.isaacthevibecoder.focusdiscipline.domain.entriesOn
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Saving reasons against a real database, and what happens to them when a task changes. */
class ReviewRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val today = LocalDate.of(2030, 1, 9)
    private val yesterday = today.minusDays(1)
    private val now = today.atTime(12, 0)
    private lateinit var database: PlannerDatabase
    private lateinit var repository: PlannerRepository

    private object NoReminders : ReminderSync {
        override fun sync(
            commitment: Commitment,
            records: List<DayRecord>,
            after: LocalDateTime,
        ) = Unit

        override fun cancel(commitmentId: Long) = Unit
    }

    @Before
    fun open() {
        database = Room.inMemoryDatabaseBuilder(context, PlannerDatabase::class.java).build()
        repository = PlannerRepository(database, NoReminders) { now }
    }

    @After
    fun close() = database.close()

    private fun task(title: String, date: LocalDate, repeat: Repeat = Repeat.NONE) =
        Commitment(title = title, startDate = date, repeat = repeat, createdOn = date)

    private suspend fun on(date: LocalDate): List<Entry> =
        entriesOn(date, database.dao().allCommitments(), database.dao().allRecords(), now)

    private suspend fun reasons() = database.dao().allMissReasons()

    @Test
    fun aReasonIsSavedWithoutChangingTheHistory(): Unit = runBlocking {
        repository.add(task("Essay", yesterday))

        repository.saveMissReason(on(yesterday).single(), MissCause.NO_TIME, "  Late shift  ")

        val saved = reasons().single()
        assertEquals(MissCause.NO_TIME, saved.cause)
        assertEquals("Late shift", saved.note)
        assertEquals(yesterday, saved.date)
        assertEquals(emptyList<DayRecord>(), database.dao().allRecords())
        assertEquals(Status.MISSED, on(yesterday).single().status)
    }

    @Test
    fun aSecondReasonReplacesTheFirst(): Unit = runBlocking {
        repository.add(task("Essay", yesterday))

        repository.saveMissReason(on(yesterday).single(), MissCause.NO_TIME, "")
        repository.saveMissReason(on(yesterday).single(), MissCause.FORGOT, "")

        assertEquals(listOf(MissCause.FORGOT), reasons().map { it.cause })
    }

    @Test
    fun onlyAMissedTaskTakesAReason(): Unit = runBlocking {
        repository.add(task("Open", today))
        repository.add(task("Done", today))
        repository.setStatus(on(today).first { it.commitment.title == "Done" }, Status.COMPLETED)

        on(today).forEach { repository.saveMissReason(it, MissCause.OTHER, "") }

        assertEquals(0, reasons().size)
    }

    @Test
    fun reschedulingKeepsTheReasonOnTheOriginalDay(): Unit = runBlocking {
        repository.add(task("Essay", yesterday))
        repository.saveMissReason(on(yesterday).single(), MissCause.PUT_OFF, "")

        repository.reschedule(on(yesterday).single(), today.plusDays(1), null)

        assertEquals(yesterday, reasons().single().date)
        assertEquals(Status.MISSED, on(yesterday).single().status)
        // A reason can still be added or changed after the task has moved on.
        repository.saveMissReason(on(yesterday).single(), MissCause.URGENT, "")
        assertEquals(MissCause.URGENT, reasons().single().cause)
        assertEquals(today.plusDays(1), on(yesterday).single().movedTo)
    }

    @Test
    fun changingOrStoppingARepeatingTaskKeepsEarlierReasons(): Unit = runBlocking {
        val monday = today.minusDays(2)
        repository.add(task("Run", monday, Repeat.DAILY))
        repository.saveMissReason(on(monday).single(), MissCause.TOO_TIRED, "")
        val original = reasons().single()

        val entry = on(today).single()
        repository.update(entry, entry.commitment.copy(title = "Jog"))
        assertEquals(listOf(original), reasons())

        repository.delete(on(today).single())
        assertEquals(listOf(original), reasons())
    }

    @Test
    fun stoppingARepeatingTaskDropsOnlyTheReasonsForRemovedDays(): Unit = runBlocking {
        repository.add(task("Run", yesterday, Repeat.DAILY))
        repository.saveMissReason(on(yesterday).single(), MissCause.TOO_TIRED, "")
        repository.setStatus(on(today).single(), Status.MISSED)
        repository.saveMissReason(on(today).single(), MissCause.FORGOT, "")
        repository.setStatus(on(today).single(), Status.TODO)

        repository.delete(on(today).single())

        assertEquals(listOf(yesterday), reasons().map { it.date })
    }

    @Test
    fun aReasonFollowsItsDayWhenARepeatingTaskIsSplit(): Unit = runBlocking {
        repository.add(task("Run", yesterday, Repeat.DAILY))
        repository.setStatus(on(today).single(), Status.MISSED)
        repository.saveMissReason(on(today).single(), MissCause.FORGOT, "")
        repository.setStatus(on(today).single(), Status.TODO)

        val entry = on(today).single()
        repository.update(entry, entry.commitment.copy(title = "Jog"))

        assertEquals(on(today).single().commitment.id, reasons().single().commitmentId)
    }
}
