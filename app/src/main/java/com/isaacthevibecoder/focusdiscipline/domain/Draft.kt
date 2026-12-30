package com.isaacthevibecoder.focusdiscipline.domain

import com.isaacthevibecoder.focusdiscipline.data.Commitment
import com.isaacthevibecoder.focusdiscipline.data.Priority
import com.isaacthevibecoder.focusdiscipline.data.Repeat
import com.isaacthevibecoder.focusdiscipline.data.TaskType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** What the user has typed into the task form. */
data class Draft(
    val date: LocalDate,
    val title: String = "",
    val description: String = "",
    val type: TaskType = TaskType.ANYTIME,
    val startTime: LocalTime = LocalTime.of(9, 0),
    val dueTime: LocalTime = LocalTime.of(17, 0),
    val priority: Priority = Priority.MEDIUM,
    val remind: Boolean = false,
    val reminderTime: LocalTime = LocalTime.of(9, 0),
    val repeat: Repeat = Repeat.NONE,
    val days: Set<DayOfWeek> = emptySet(),
) {
    val time: LocalTime?
        get() = when (type) {
            TaskType.SCHEDULED -> startTime
            TaskType.DEADLINE -> dueTime
            TaskType.ANYTIME -> null
        }

    /** A sensible reminder time to start from: a little before the task. */
    fun suggestedReminder(): LocalTime = when (type) {
        TaskType.SCHEDULED ->
            if (startTime >= LocalTime.of(0, 10)) startTime.minusMinutes(10) else startTime
        TaskType.DEADLINE ->
            if (dueTime >= LocalTime.of(1, 0)) dueTime.minusHours(1) else dueTime
        TaskType.ANYTIME -> LocalTime.of(9, 0)
    }

    fun toCommitment(createdOn: LocalDate) = Commitment(
        title = title.trim(),
        description = description.trim(),
        type = type,
        startDate = date,
        time = time,
        priority = priority,
        reminder = if (remind) reminderTime else null,
        repeat = repeat,
        repeatDays = if (repeat == Repeat.SELECTED_DAYS) days else emptySet(),
        createdOn = createdOn,
    )

    companion object {
        fun from(entry: Entry): Draft {
            val c = entry.commitment
            val blank = Draft(date = entry.date)
            return blank.copy(
                title = c.title,
                description = c.description,
                type = c.type,
                startTime = c.time.takeIf { c.type == TaskType.SCHEDULED } ?: blank.startTime,
                dueTime = c.time.takeIf { c.type == TaskType.DEADLINE } ?: blank.dueTime,
                priority = c.priority,
                remind = c.reminder != null,
                reminderTime = c.reminder ?: blank.reminderTime,
                repeat = c.repeat,
                days = c.repeatDays,
            )
        }
    }
}

enum class DraftProblem { NO_TITLE, NO_DAYS, DEADLINE_PASSED, REMINDER_PASSED }

fun problemWith(draft: Draft, editing: Entry?, now: LocalDateTime): DraftProblem? {
    val today = now.toLocalDate()
    val onThisDate = draft.repeat != Repeat.SELECTED_DAYS || draft.date.dayOfWeek in draft.days
    val reminderChanged = editing == null || editing.commitment.reminder != draft.reminderTime
    return when {
        draft.title.isBlank() -> DraftProblem.NO_TITLE
        draft.repeat == Repeat.SELECTED_DAYS && draft.days.isEmpty() -> DraftProblem.NO_DAYS
        draft.type == TaskType.DEADLINE && draft.date == today && onThisDate &&
            draft.dueTime <= now.toLocalTime() -> DraftProblem.DEADLINE_PASSED
        draft.remind && draft.repeat == Repeat.NONE && reminderChanged &&
            draft.date.atTime(draft.reminderTime) <= now -> DraftProblem.REMINDER_PASSED
        else -> null
    }
}
