package com.isaacthevibecoder.focusdiscipline.domain

import com.isaacthevibecoder.focusdiscipline.data.Commitment
import com.isaacthevibecoder.focusdiscipline.data.DayRecord
import com.isaacthevibecoder.focusdiscipline.data.Repeat
import com.isaacthevibecoder.focusdiscipline.data.Status
import com.isaacthevibecoder.focusdiscipline.data.TaskType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

/** One commitment as it appears on one day. */
data class Entry(
    val commitment: Commitment,
    val date: LocalDate,
    val status: Status,
    /** True once it is too late to do the task on time. */
    val overdue: Boolean,
    val record: DayRecord?,
) {
    val movedTo: LocalDate? get() = record?.movedTo
}

enum class Action { COMPLETE, START, MARK_MISSED, UNDO, RESCHEDULE, EDIT, DELETE }

fun Commitment.occursOn(date: LocalDate): Boolean {
    if (date < startDate) return false
    if (endDate != null && date > endDate) return false
    return when (repeat) {
        Repeat.NONE -> date == startDate
        Repeat.DAILY -> true
        Repeat.WEEKLY -> date.dayOfWeek == startDate.dayOfWeek
        Repeat.SELECTED_DAYS -> date.dayOfWeek in repeatDays
    }
}

fun firstOccurrence(commitment: Commitment): LocalDate =
    generateSequence(commitment.startDate) { it.plusDays(1) }
        .take(8)
        .firstOrNull { commitment.occursOn(it) }
        ?: commitment.startDate

/** A deadline is missed once its time passes. Other tasks are missed once their day ends. */
fun isOverdue(commitment: Commitment, date: LocalDate, now: LocalDateTime): Boolean =
    if (commitment.type == TaskType.DEADLINE && commitment.time != null) {
        now > date.atTime(commitment.time)
    } else {
        date < now.toLocalDate()
    }

fun entryOf(
    commitment: Commitment,
    date: LocalDate,
    record: DayRecord?,
    now: LocalDateTime,
): Entry {
    val overdue = isOverdue(commitment, date, now)
    val saved = record?.status
    // Anything already decided stays as it is. Time never turns "Completed" into "Missed".
    val decided = saved == Status.COMPLETED || saved == Status.MISSED ||
        saved == Status.RESCHEDULED
    val status: Status = when {
        saved != null && decided -> saved
        overdue -> Status.MISSED
        else -> saved ?: Status.TODO
    }
    return Entry(commitment, date, status, overdue, record)
}

fun entriesOn(
    date: LocalDate,
    commitments: List<Commitment>,
    records: List<DayRecord>,
    now: LocalDateTime,
): List<Entry> {
    val onThisDay = records.filter { it.date == date }.associateBy { it.commitmentId }
    return commitments
        .mapNotNull { commitment ->
            val record = onThisDay[commitment.id]
            if (record == null && !commitment.occursOn(date)) {
                null
            } else {
                entryOf(commitment, date, record, now)
            }
        }
        .sortedWith(
            compareBy<Entry> { it.commitment.time ?: LocalTime.MAX }
                .thenByDescending { it.commitment.priority }
                .thenBy { it.commitment.title.lowercase() },
        )
}

/** What the user may do with an entry. These rules protect the history. */
fun actionsFor(entry: Entry, today: LocalDate): List<Action> {
    if (entry.movedTo != null) return emptyList()

    val commitment = entry.commitment
    val status = entry.status
    val canBegin = entry.date <= today || commitment.type == TaskType.DEADLINE
    val open = status == Status.TODO || status == Status.IN_PROGRESS
    // A one-off task added after its day was never a real promise for that day.
    val addedLater = commitment.repeat == Repeat.NONE && commitment.createdOn > entry.date

    return buildList {
        if (status != Status.COMPLETED && canBegin) add(Action.COMPLETE)
        if (status == Status.TODO && canBegin) add(Action.START)
        if (open && entry.date <= today) add(Action.MARK_MISSED)
        if (status == Status.COMPLETED || status == Status.IN_PROGRESS ||
            (status == Status.MISSED && !entry.overdue)
        ) {
            add(Action.UNDO)
        }
        if (status != Status.COMPLETED) add(Action.RESCHEDULE)
        if (open && entry.date >= today) add(Action.EDIT)
        if ((entry.date >= today && status != Status.MISSED) || addedLater) add(Action.DELETE)
    }
}

/** True when a task was ticked after it was due. */
fun wasTickedLate(entry: Entry): Boolean {
    val completedAt = entry.record?.completedAt ?: return false
    val commitment = entry.commitment
    val due = if (commitment.type == TaskType.DEADLINE && commitment.time != null) {
        entry.date.atTime(commitment.time)
    } else {
        entry.date.plusDays(1).atStartOfDay()
    }
    return completedAt > due
}

/** The next time a reminder should ring, or null if there is none. */
fun nextReminder(
    commitment: Commitment,
    records: List<DayRecord>,
    after: LocalDateTime,
): LocalDateTime? {
    val time = commitment.reminder ?: return null
    val finished = records
        .filter { it.status != Status.TODO && it.status != Status.IN_PROGRESS }
        .map { it.date }
        .toSet()
    val first = if (commitment.startDate > after.toLocalDate()) {
        commitment.startDate
    } else {
        after.toLocalDate()
    }
    return generateSequence(first) { it.plusDays(1) }
        .take(370)
        .filter { commitment.occursOn(it) && it !in finished }
        .map { it.atTime(time) }
        .firstOrNull { it > after }
}

/** Monday to Sunday of the week holding [date]. */
fun weekOf(date: LocalDate): List<LocalDate> {
    val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return List(7) { monday.plusDays(it.toLong()) }
}
