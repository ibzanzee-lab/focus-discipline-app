package com.fdxdiscipline.app.ui.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fdxdiscipline.app.data.MissCause
import com.fdxdiscipline.app.data.PlannerRepository
import com.fdxdiscipline.app.domain.DailyReview
import com.fdxdiscipline.app.domain.Entry
import com.fdxdiscipline.app.domain.entriesOn
import com.fdxdiscipline.app.domain.reviewOf
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReviewState(val today: LocalDate, val review: DailyReview)

class ReviewViewModel(
    private val repository: PlannerRepository,
    private val clock: () -> LocalDateTime = { LocalDateTime.now() },
) : ViewModel() {
    private val selected = MutableStateFlow(clock().toLocalDate())

    // Lets tasks turn into "Missed" while the screen is open.
    private val time = flow {
        while (true) {
            emit(clock())
            delay(30_000)
        }
    }

    /** Null until the saved plans have been read. */
    val state = combine(
        repository.commitments,
        repository.records,
        repository.missReasons,
        selected,
        time,
    ) { commitments, records, reasons, date, _ ->
        val now = clock()
        ReviewState(
            today = now.toLocalDate(),
            review = reviewOf(date, entriesOn(date, commitments, records, now), reasons),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun previousDay() {
        selected.value = selected.value.minusDays(1)
    }

    /** A review looks back, so it never goes past today. */
    fun nextDay() {
        if (selected.value < clock().toLocalDate()) selected.value = selected.value.plusDays(1)
    }

    fun saveReason(entry: Entry, cause: MissCause, note: String) {
        viewModelScope.launch { repository.saveMissReason(entry, cause, note) }
    }
}
