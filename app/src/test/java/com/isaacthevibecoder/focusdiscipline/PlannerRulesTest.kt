package com.isaacthevibecoder.focusdiscipline

import com.isaacthevibecoder.focusdiscipline.data.Commitment
import com.isaacthevibecoder.focusdiscipline.data.DayRecord
import com.isaacthevibecoder.focusdiscipline.data.Repeat
import com.isaacthevibecoder.focusdiscipline.data.Status
import com.isaacthevibecoder.focusdiscipline.data.TaskType
import com.isaacthevibecoder.focusdiscipline.domain.Action
import com.isaacthevibecoder.focusdiscipline.domain.Draft
import com.isaacthevibecoder.focusdiscipline.domain.DraftProblem
import com.isaacthevibecoder.focusdiscipline.domain.actionsFor
import com.isaacthevibecoder.focusdiscipline.domain.entryOf
import com.isaacthevibecoder.focusdiscipline.domain.firstOccurrence
import com.isaacthevibecoder.focusdiscipline.domain.nextReminder
import com.isaacthevibecoder.focusdiscipline.domain.occursOn
import com.isaacthevibecoder.focusdiscipline.domain.problemWith
import com.isaacthevibecoder.focusdiscipline.domain.wasTickedLate
import com.isaacthevibecoder.focusdiscipline.domain.weekOf
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlannerRulesTest {
    // A Wednesday at noon.
    private val today = LocalDate.of(2030, 1, 9)
    private val now = today.atTime(12, 0)

    private fun task(
        date: LocalDate = today,
        type: TaskType = TaskType.ANYTIME,
        time: LocalTime? = null,
        repeat: Repeat = Repeat.NONE,
    ) = Commitment(
        id = 1,
        title = "Task",
        startDate = date,
        type = type,
        time = time,
        repeat = repeat,
        createdOn = date,
    )

    @Test
    fun dailyAndWeeklyTasksAppearOnTheRightDays() {
        val daily = task(repeat = Repeat.DAILY)
        assertFalse(daily.occursOn(today.minusDays(1)))
        assertTrue(daily.occursOn(today.plusDays(20)))
        assertFalse(daily.copy(endDate = today).occursOn(today.plusDays(1)))

        val weekly = task(repeat = Repeat.WEEKLY)
        assertTrue(weekly.occursOn(today.plusWeeks(1)))
        assertFalse(weekly.occursOn(today.plusDays(1)))
    }

    @Test
    fun selectedDaysOnlyUseThoseDays() {
        val task = task(repeat = Repeat.SELECTED_DAYS)
            .copy(repeatDays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY))
        assertFalse(task.occursOn(today))
        assertTrue(task.occursOn(today.plusDays(2)))
        assertTrue(task.occursOn(today.plusDays(5)))
        assertEquals(today.plusDays(2), firstOccurrence(task))
    }

    @Test
    fun deadlinesAreMissedAtTheirTimeAndOtherTasksAtTheEndOfTheDay() {
        val ten = LocalTime.of(10, 0)
        val deadline = task(type = TaskType.DEADLINE, time = ten)
        val scheduled = task(type = TaskType.SCHEDULED, time = ten)

        assertEquals(Status.MISSED, entryOf(deadline, today, null, now).status)
        assertEquals(Status.TODO, entryOf(scheduled, today, null, now).status)
        assertEquals(Status.MISSED, entryOf(scheduled, today, null, now.plusDays(1)).status)
    }

    @Test
    fun aCompletedTaskNeverBecomesMissed() {
        val record = DayRecord(1, today, Status.COMPLETED, completedAt = now)
        assertEquals(Status.COMPLETED, entryOf(task(), today, record, now.plusDays(9)).status)
    }

    @Test
    fun actionsProtectTheHistory() {
        val moved = DayRecord(1, today, Status.MISSED, movedTo = today.plusDays(1))
        assertTrue(actionsFor(entryOf(task(), today, moved, now), today).isEmpty())

        val tomorrow = today.plusDays(1)
        val future = actionsFor(entryOf(task(tomorrow), tomorrow, null, now), today)
        assertFalse(Action.COMPLETE in future)
        assertFalse(Action.MARK_MISSED in future)

        val yesterday = today.minusDays(1)
        val missed = actionsFor(entryOf(task(yesterday), yesterday, null, now), today)
        assertTrue(Action.RESCHEDULE in missed)
        assertFalse(Action.EDIT in missed)
        assertFalse(Action.DELETE in missed)

        val addedLater = task(yesterday).copy(createdOn = today)
        val backdated = actionsFor(entryOf(addedLater, yesterday, null, now), today)
        assertTrue(Action.DELETE in backdated)
    }

    @Test
    fun tickingAfterTheDayIsMarkedLate() {
        val yesterday = today.minusDays(1)
        val record = DayRecord(1, yesterday, Status.COMPLETED, completedAt = now)
        assertTrue(wasTickedLate(entryOf(task(yesterday), yesterday, record, now)))
    }

    @Test
    fun remindersSkipFinishedDaysAndPastTimes() {
        val three = LocalTime.of(15, 0)
        val once = task().copy(reminder = three)
        assertEquals(today.atTime(three), nextReminder(once, emptyList(), now))
        assertNull(nextReminder(once, emptyList(), today.atTime(16, 0)))
        assertNull(nextReminder(task(), emptyList(), now))

        val daily = once.copy(repeat = Repeat.DAILY)
        val done = DayRecord(1, today, Status.COMPLETED)
        assertEquals(today.plusDays(1).atTime(three), nextReminder(daily, listOf(done), now))
    }

    @Test
    fun theWeekRunsFromMondayToSunday() {
        val week = weekOf(today)
        assertEquals(7, week.size)
        assertEquals(DayOfWeek.MONDAY, week.first().dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, week.last().dayOfWeek)
        assertTrue(today in week)
    }

    @Test
    fun theFormExplainsWhatIsWrong() {
        val good = Draft(date = today, title = "Study")
        assertNull(problemWith(good, null, now))
        assertEquals(DraftProblem.NO_TITLE, problemWith(good.copy(title = " "), null, now))
        assertEquals(
            DraftProblem.NO_DAYS,
            problemWith(good.copy(repeat = Repeat.SELECTED_DAYS), null, now),
        )
        assertEquals(
            DraftProblem.DEADLINE_PASSED,
            problemWith(good.copy(type = TaskType.DEADLINE, dueTime = LocalTime.of(8, 0)), null, now),
        )
        assertEquals(
            DraftProblem.REMINDER_PASSED,
            problemWith(good.copy(remind = true, reminderTime = LocalTime.of(8, 0)), null, now),
        )
    }
}
