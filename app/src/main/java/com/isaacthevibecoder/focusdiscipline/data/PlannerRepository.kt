package com.isaacthevibecoder.focusdiscipline.data

import androidx.room.withTransaction
import com.isaacthevibecoder.focusdiscipline.domain.Entry
import com.isaacthevibecoder.focusdiscipline.domain.cleanNote
import com.isaacthevibecoder.focusdiscipline.domain.entryOf
import com.isaacthevibecoder.focusdiscipline.domain.occursOn
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Keeps phone reminders in step with the saved plan. */
interface ReminderSync {
    fun sync(commitment: Commitment, records: List<DayRecord>, after: LocalDateTime)
    fun cancel(commitmentId: Long)
}

/** The only place that changes the plan, so the history rules are enforced in one spot. */
class PlannerRepository(
    private val database: PlannerDatabase,
    private val reminders: ReminderSync,
    private val now: () -> LocalDateTime = { LocalDateTime.now() },
) {
    private val dao = database.dao()

    val commitments = dao.observeCommitments()
    val records = dao.observeRecords()
    val missReasons = dao.observeMissReasons()

    suspend fun add(commitment: Commitment): Long {
        val id = dao.insert(commitment)
        resync(id)
        return id
    }

    /** Sets what happened on a day. [Status.TODO] clears it. Rescheduled days cannot change. */
    suspend fun setStatus(entry: Entry, status: Status) {
        val id = entry.commitment.id
        database.withTransaction {
            if (dao.record(id, entry.date)?.movedTo != null) return@withTransaction
            if (status == Status.TODO) {
                dao.deleteRecord(id, entry.date)
            } else {
                val completedAt = if (status == Status.COMPLETED) now() else null
                dao.save(DayRecord(id, entry.date, status, completedAt))
            }
        }
        resync(id)
    }

    /**
     * Records why a commitment was missed. Ignored unless that day really is missed. The day's
     * record is left as it is.
     */
    suspend fun saveMissReason(entry: Entry, cause: MissCause, note: String) {
        val id = entry.commitment.id
        database.withTransaction {
            val commitment = dao.commitment(id) ?: return@withTransaction
            val record = dao.record(id, entry.date)
            if (record == null && !commitment.occursOn(entry.date)) return@withTransaction
            val status = entryOf(commitment, entry.date, record, now()).status
            if (status != Status.MISSED) return@withTransaction
            dao.save(MissReason(id, entry.date, cause, cleanNote(note), now()))
        }
    }

    /** Copies the task to a new date and leaves the original day in the history. */
    suspend fun reschedule(entry: Entry, newDate: LocalDate, newTime: LocalTime?) {
        val original = entry.commitment
        val today = now().toLocalDate()
        require(newDate >= today) { "A task can only move to today or later" }

        val copyId = database.withTransaction {
            if (dao.record(original.id, entry.date)?.movedTo != null) return@withTransaction null
            val status = if (entry.status == Status.MISSED) Status.MISSED else Status.RESCHEDULED
            dao.save(DayRecord(original.id, entry.date, status, movedTo = newDate))
            dao.insert(
                original.copy(
                    id = 0,
                    startDate = newDate,
                    time = newTime ?: original.time,
                    repeat = Repeat.NONE,
                    repeatDays = emptySet(),
                    endDate = null,
                    movedFromId = original.id,
                    movedFromDate = entry.date,
                    createdOn = today,
                ),
            )
        }
        resync(original.id)
        if (copyId != null) resync(copyId)
    }

    /** Applies an edit from the entry's day onward. Earlier days of a repeating task are kept. */
    suspend fun update(entry: Entry, changed: Commitment) {
        val id = entry.commitment.id
        val from = entry.date
        val newId = database.withTransaction {
            val old = dao.commitment(id) ?: return@withTransaction null
            if (!hasHistoryBefore(old, from)) {
                dao.update(
                    changed.copy(
                        id = id,
                        startDate = from,
                        endDate = if (changed.repeat == Repeat.NONE) null else old.endDate,
                        movedFromId = old.movedFromId,
                        movedFromDate = old.movedFromDate,
                        createdOn = old.createdOn,
                    ),
                )
                id
            } else {
                dao.update(old.copy(endDate = from.minusDays(1)))
                val created = dao.insert(
                    changed.copy(id = 0, startDate = from, endDate = old.endDate),
                )
                dao.moveRecords(id, created, from)
                dao.moveMissReasons(id, created, from)
                dao.relinkMovedCopies(id, created, from)
                created
            }
        }
        resync(id)
        if (newId != null && newId != id) resync(newId)
    }

    /** Deletes a task. A repeating task stops from this day and keeps its earlier days. */
    suspend fun delete(entry: Entry) {
        val id = entry.commitment.id
        database.withTransaction {
            val old = dao.commitment(id) ?: return@withTransaction
            if (hasHistoryBefore(old, entry.date)) {
                dao.update(old.copy(endDate = entry.date.minusDays(1)))
                dao.deleteRecordsFrom(id, entry.date)
                dao.deleteMissReasonsFrom(id, entry.date)
            } else {
                unlockOriginal(old)
                dao.deleteCommitment(id)
            }
        }
        resync(id)
        entry.commitment.movedFromId?.let { resync(it) }
    }

    /**
     * Called when a reminder alarm rings. Returns the task to show, or null if it no longer
     * needs a reminder, and sets the next alarm for repeating tasks.
     */
    suspend fun reminderDue(id: Long, date: LocalDate): Commitment? {
        val commitment = dao.commitment(id) ?: return null
        val time = commitment.reminder ?: return null
        val records = dao.recordsFor(id)
        val record = records.firstOrNull { it.date == date }

        val rangAt = date.atTime(time)
        val current = now()
        reminders.sync(commitment, records, if (current > rangAt) current else rangAt)

        val stillOpen = if (record == null) {
            commitment.occursOn(date)
        } else {
            record.status == Status.TODO || record.status == Status.IN_PROGRESS
        }
        return commitment.takeIf { stillOpen }
    }

    /** Sets all alarms again, for example after the phone restarts. */
    suspend fun syncReminders() {
        dao.allCommitments().forEach { resync(it.id) }
    }

    private suspend fun resync(id: Long) {
        val commitment = dao.commitment(id)
        if (commitment == null) {
            reminders.cancel(id)
        } else {
            reminders.sync(commitment, dao.recordsFor(id), now())
        }
    }

    private suspend fun hasHistoryBefore(commitment: Commitment, date: LocalDate): Boolean {
        if (commitment.repeat == Repeat.NONE) return false
        if (dao.recordsFor(commitment.id).any { it.date < date }) return true
        return generateSequence(commitment.startDate) { it.plusDays(1) }
            .takeWhile { it < date }
            .any { commitment.occursOn(it) }
    }

    /** If a rescheduled copy is deleted, the original day can be rescheduled again. */
    private suspend fun unlockOriginal(copy: Commitment) {
        val originalId = copy.movedFromId ?: return
        val originalDate = copy.movedFromDate ?: return
        val record = dao.record(originalId, originalDate) ?: return
        if (record.status == Status.RESCHEDULED) {
            dao.deleteRecord(originalId, originalDate)
        } else {
            dao.save(record.copy(movedTo = null))
        }
    }
}
