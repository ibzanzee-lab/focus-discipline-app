package com.fdxdiscipline.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fdxdiscipline.app.data.PlannerRepository
import com.fdxdiscipline.app.domain.entriesOn
import com.fdxdiscipline.app.domain.weekOf
import com.fdxdiscipline.app.ui.planner.PlannerDay
import java.time.LocalDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

/** The current week, for the figures on Home and Progress. */
data class Overview(val now: LocalDateTime, val week: List<PlannerDay>) {
    val today: PlannerDay get() = week.first { it.date == now.toLocalDate() }
}

class OverviewViewModel(
    repository: PlannerRepository,
    clock: () -> LocalDateTime = { LocalDateTime.now() },
) : ViewModel() {
    private val time = flow {
        while (true) {
            emit(clock())
            delay(30_000)
        }
    }

    /** Null until the saved plans have been read. */
    val state = combine(repository.commitments, repository.records, time) {
            commitments, records, _ ->
        val now = clock()
        Overview(
            now = now,
            week = weekOf(now.toLocalDate()).map {
                PlannerDay(it, entriesOn(it, commitments, records, now))
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
