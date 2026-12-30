package com.isaacthevibecoder.focusdiscipline

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.isaacthevibecoder.focusdiscipline.data.Commitment
import com.isaacthevibecoder.focusdiscipline.data.DayRecord
import com.isaacthevibecoder.focusdiscipline.data.PlannerDatabase
import com.isaacthevibecoder.focusdiscipline.data.PlannerRepository
import com.isaacthevibecoder.focusdiscipline.data.Priority
import com.isaacthevibecoder.focusdiscipline.data.ReminderSync
import com.isaacthevibecoder.focusdiscipline.data.Repeat
import com.isaacthevibecoder.focusdiscipline.data.Status
import com.isaacthevibecoder.focusdiscipline.data.TaskType
import com.isaacthevibecoder.focusdiscipline.domain.Entry
import com.isaacthevibecoder.focusdiscipline.domain.entriesOn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Runs against a real database on Android. */
class PlannerRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val today = LocalDate.of(2030, 1, 9)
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

    @Test
    fun reschedulingAMissedTaskKeepsTheOriginalRecord(): Unit = runBlocking {
        val yesterday = today.minusDays(1)
        val friday = today.plusDays(2)
        repository.add(task("Essay", yesterday))
        val missed = on(yesterday).single()

        repository.reschedule(missed, friday, null)
        // Neither of these may change the history or make a second copy.
        repository.setStatus(missed, Status.COMPLETED)
        repository.reschedule(missed, friday, null)

        val original = on(yesterday).single()
        assertEquals(Status.MISSED, original.status)
        assertEquals(friday, original.movedTo)
        val copy = on(friday).single()
        assertEquals(Status.TODO, copy.status)
        assertEquals(yesterday, copy.commitment.movedFromDate)
    }

    @Test
    fun editingARepeatingTaskLeavesEarlierDaysAlone(): Unit = runBlocking {
        val monday = today.minusDays(2)
        repository.add(task("Run", monday, Repeat.DAILY))
        repository.setStatus(on(monday).single(), Status.COMPLETED)

        val entry = on(today).single()
        repository.update(entry, entry.commitment.copy(title = "Jog"))

        assertEquals("Run", on(monday).single().commitment.title)
        assertEquals(Status.COMPLETED, on(monday).single().status)
        assertEquals("Run", on(today.minusDays(1)).single().commitment.title)
        assertEquals("Jog", on(today).single().commitment.title)
        assertEquals("Jog", on(today.plusDays(1)).single().commitment.title)
    }

    @Test
    fun deletingARepeatingTaskKeepsEarlierDays(): Unit = runBlocking {
        val monday = today.minusDays(2)
        repository.add(task("Run", monday, Repeat.DAILY))

        repository.delete(on(today).single())

        assertEquals(Status.MISSED, on(monday).single().status)
        assertEquals(emptyList<Entry>(), on(today))
        assertEquals(emptyList<Entry>(), on(today.plusDays(1)))
    }

    @Test
    fun deletingAMovedCopyUnlocksTheOriginal(): Unit = runBlocking {
        repository.add(task("Read", today))
        repository.reschedule(on(today).single(), today.plusDays(1), null)

        repository.delete(on(today.plusDays(1)).single())

        val original = on(today).single()
        assertEquals(Status.TODO, original.status)
        assertEquals(null, original.movedTo)
    }

    @Test
    fun plansSurviveClosingAndOpeningTheDatabase(): Unit = runBlocking {
        val name = "persistence-test.db"
        context.deleteDatabase(name)
        fun openFile() =
            Room.databaseBuilder(context, PlannerDatabase::class.java, name).build()

        val saved = Commitment(
            id = 1,
            title = "Revision",
            description = "Chapters 1 to 3",
            type = TaskType.DEADLINE,
            startDate = today,
            time = LocalTime.of(17, 30),
            priority = Priority.HIGH,
            reminder = LocalTime.of(16, 0),
            repeat = Repeat.SELECTED_DAYS,
            repeatDays = setOf(DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY),
            createdOn = today,
        )
        val record = DayRecord(1, today, Status.COMPLETED, completedAt = now)

        val first = openFile()
        first.dao().insert(saved)
        first.dao().save(record)
        first.close()

        val second = openFile()
        assertEquals(listOf(saved), second.dao().allCommitments())
        assertEquals(listOf(record), second.dao().allRecords())
        second.close()
        context.deleteDatabase(name)
    }
}
