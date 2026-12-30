package com.isaacthevibecoder.focusdiscipline.ui.planner

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.isaacthevibecoder.focusdiscipline.data.PlannerRepository
import com.isaacthevibecoder.focusdiscipline.data.Status
import com.isaacthevibecoder.focusdiscipline.domain.Draft
import com.isaacthevibecoder.focusdiscipline.domain.DraftProblem
import com.isaacthevibecoder.focusdiscipline.domain.Entry
import com.isaacthevibecoder.focusdiscipline.domain.entriesOn
import com.isaacthevibecoder.focusdiscipline.domain.firstOccurrence
import com.isaacthevibecoder.focusdiscipline.domain.problemWith
import com.isaacthevibecoder.focusdiscipline.domain.weekOf
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PlannerMode { DAY, WEEK }

data class PlannerDay(val date: LocalDate, val entries: List<Entry>)

data class PlannerState(
    val now: LocalDateTime,
    val selected: LocalDate,
    val mode: PlannerMode,
    val days: List<PlannerDay>,
) {
    val today: LocalDate get() = now.toLocalDate()
}

/** The open task form. [editing] is null for a new task. */
data class Editor(
    val draft: Draft,
    val editing: Entry? = null,
    val problem: DraftProblem? = null,
)

class PlannerViewModel(
    private val repository: PlannerRepository,
    private val clock: () -> LocalDateTime = { LocalDateTime.now() },
) : ViewModel() {
    private val selected = MutableStateFlow(clock().toLocalDate())
    private val mode = MutableStateFlow(PlannerMode.DAY)

    // Lets tasks turn into "Missed" while the screen is open.
    private val time = flow {
        while (true) {
            emit(clock())
            delay(30_000)
        }
    }

    var editor by mutableStateOf<Editor?>(null)
        private set

    val state = combine(
        repository.commitments,
        repository.records,
        selected,
        mode,
        time,
    ) { commitments, records, date, currentMode, _ ->
        val now = clock()
        val dates = if (currentMode == PlannerMode.DAY) listOf(date) else weekOf(date)
        PlannerState(
            now = now,
            selected = date,
            mode = currentMode,
            days = dates.map { PlannerDay(it, entriesOn(it, commitments, records, now)) },
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        clock().let { now ->
            PlannerState(now, now.toLocalDate(), PlannerMode.DAY, emptyList())
        },
    )

    fun select(date: LocalDate) {
        selected.value = date
    }

    fun show(newMode: PlannerMode) {
        mode.value = newMode
    }

    fun move(steps: Long) {
        selected.value = if (mode.value == PlannerMode.DAY) {
            selected.value.plusDays(steps)
        } else {
            selected.value.plusWeeks(steps)
        }
    }

    fun newTask(date: LocalDate) {
        editor = Editor(Draft(date = date))
    }

    fun edit(entry: Entry) {
        editor = Editor(Draft.from(entry), editing = entry)
    }

    fun change(draft: Draft) {
        editor = editor?.copy(draft = draft, problem = null)
    }

    fun closeEditor() {
        editor = null
    }

    fun save() {
        val open = editor ?: return
        val now = clock()
        val problem = problemWith(open.draft, open.editing, now)
        if (problem != null) {
            editor = open.copy(problem = problem)
            return
        }
        editor = null
        val commitment = open.draft.toCommitment(createdOn = now.toLocalDate())
        viewModelScope.launch {
            if (open.editing == null) {
                repository.add(commitment)
                selected.value = firstOccurrence(commitment)
            } else {
                repository.update(open.editing, commitment)
            }
        }
    }

    fun setStatus(entry: Entry, status: Status) {
        viewModelScope.launch { repository.setStatus(entry, status) }
    }

    fun reschedule(entry: Entry, date: LocalDate, time: LocalTime?) {
        viewModelScope.launch { repository.reschedule(entry, date, time) }
    }

    fun delete(entry: Entry) {
        viewModelScope.launch { repository.delete(entry) }
    }
}
