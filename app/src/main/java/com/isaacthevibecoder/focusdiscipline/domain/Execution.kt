package com.isaacthevibecoder.focusdiscipline.domain

import com.isaacthevibecoder.focusdiscipline.data.Status

/** What became of a set of commitments. A task moved in advance is not counted. */
data class Execution(val completed: Int, val missed: Int, val open: Int) {
    val total: Int get() = completed + missed + open

    /** Percentage of finished commitments that were completed, or null before any is finished. */
    val rate: Int? get() = if (completed + missed == 0) null else completed * 100 / (completed + missed)
}

fun executionOf(entries: List<Entry>): Execution = Execution(
    completed = entries.count { it.status == Status.COMPLETED },
    // A missed task stays missed after it is moved to another day.
    missed = entries.count { it.status == Status.MISSED },
    open = entries.count { it.isOpen },
)

/** The open commitments to do next: anything already started, then by time of day. */
fun nextUp(entries: List<Entry>, limit: Int = 3): List<Entry> = entries
    .filter { it.isOpen }
    .sortedBy { if (it.status == Status.IN_PROGRESS) 0 else 1 }
    .take(limit)

private val Entry.isOpen: Boolean
    get() = status == Status.TODO || status == Status.IN_PROGRESS
