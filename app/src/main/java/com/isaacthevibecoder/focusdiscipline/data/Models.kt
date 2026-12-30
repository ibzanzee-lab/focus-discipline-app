package com.isaacthevibecoder.focusdiscipline.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class TaskType { SCHEDULED, DEADLINE, ANYTIME }

enum class Priority { LOW, MEDIUM, HIGH }

enum class Repeat { NONE, DAILY, WEEKLY, SELECTED_DAYS }

enum class Status { TODO, IN_PROGRESS, COMPLETED, MISSED, RESCHEDULED }

/** A promise the user made: one task, or a rule for a repeating task. */
@Entity(tableName = "commitments")
data class Commitment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val type: TaskType = TaskType.ANYTIME,
    /** The task's date, or the first day of a repeating task. */
    val startDate: LocalDate,
    /** Start time of a scheduled task, or due time of a deadline task. */
    val time: LocalTime? = null,
    val priority: Priority = Priority.MEDIUM,
    /** Time of day to send a reminder, or null for none. */
    val reminder: LocalTime? = null,
    val repeat: Repeat = Repeat.NONE,
    val repeatDays: Set<DayOfWeek> = emptySet(),
    /** Last day of a repeating task that was changed or stopped. */
    val endDate: LocalDate? = null,
    /** Set when this task was made by rescheduling another one. */
    val movedFromId: Long? = null,
    val movedFromDate: LocalDate? = null,
    val createdOn: LocalDate,
)

/** What happened to a commitment on one day. A day with no record has not been acted on. */
@Entity(
    tableName = "day_records",
    primaryKeys = ["commitmentId", "date"],
    foreignKeys = [
        ForeignKey(
            entity = Commitment::class,
            parentColumns = ["id"],
            childColumns = ["commitmentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class DayRecord(
    val commitmentId: Long,
    val date: LocalDate,
    val status: Status,
    val completedAt: LocalDateTime? = null,
    /** Set once rescheduled. The record is then locked so history cannot be rewritten. */
    val movedTo: LocalDate? = null,
)
