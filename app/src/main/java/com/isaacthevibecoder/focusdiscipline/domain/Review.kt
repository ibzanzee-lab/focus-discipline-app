package com.isaacthevibecoder.focusdiscipline.domain

import com.isaacthevibecoder.focusdiscipline.data.MissReason
import com.isaacthevibecoder.focusdiscipline.data.Status
import java.time.LocalDate

/** The longest note that can be saved with a reason. */
const val NOTE_LIMIT = 200

fun cleanNote(text: String): String = text.trim().take(NOTE_LIMIT)

/** A missed commitment and the reason given for it, if any. */
data class MissedItem(val entry: Entry, val reason: MissReason?)

/** One day looked back on: what was done, what was not, and why. */
data class DailyReview(
    val date: LocalDate,
    val completed: List<Entry>,
    val missed: List<MissedItem>,
    /** Still to do. Only today can have any. */
    val open: List<Entry>,
    /** Moved to another day before they were missed. */
    val moved: List<Entry>,
) {
    val isEmpty: Boolean
        get() = completed.isEmpty() && missed.isEmpty() && open.isEmpty() && moved.isEmpty()

    /** The same figures Home and Progress show for this day. */
    val execution: Execution get() = Execution(completed.size, missed.size, open.size)
}

/** Builds the review of [date] from that day's [entries]. */
fun reviewOf(date: LocalDate, entries: List<Entry>, reasons: List<MissReason>): DailyReview {
    val onThisDay = reasons.filter { it.date == date }.associateBy { it.commitmentId }
    return DailyReview(
        date = date,
        completed = entries.filter { it.status == Status.COMPLETED },
        missed = entries
            .filter { it.status == Status.MISSED }
            .map { MissedItem(it, onThisDay[it.commitment.id]) },
        open = entries.filter { it.status == Status.TODO || it.status == Status.IN_PROGRESS },
        moved = entries.filter { it.status == Status.RESCHEDULED },
    )
}
