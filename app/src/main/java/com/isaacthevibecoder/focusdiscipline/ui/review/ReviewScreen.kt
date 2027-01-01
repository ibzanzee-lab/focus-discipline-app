package com.isaacthevibecoder.focusdiscipline.ui.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.isaacthevibecoder.focusdiscipline.FocusDisciplineApplication
import com.isaacthevibecoder.focusdiscipline.R
import com.isaacthevibecoder.focusdiscipline.domain.DailyReview
import com.isaacthevibecoder.focusdiscipline.domain.Entry
import com.isaacthevibecoder.focusdiscipline.domain.MissedItem
import com.isaacthevibecoder.focusdiscipline.domain.wasTickedLate
import com.isaacthevibecoder.focusdiscipline.ui.components.Panel
import com.isaacthevibecoder.focusdiscipline.ui.components.ScreenColumn
import com.isaacthevibecoder.focusdiscipline.ui.components.ScreenHeader
import com.isaacthevibecoder.focusdiscipline.ui.components.SecondaryButton
import com.isaacthevibecoder.focusdiscipline.ui.components.SectionLabel
import com.isaacthevibecoder.focusdiscipline.ui.planner.details
import com.isaacthevibecoder.focusdiscipline.ui.planner.formatDate
import com.isaacthevibecoder.focusdiscipline.ui.screens.Totals
import com.isaacthevibecoder.focusdiscipline.ui.theme.ControlShape
import com.isaacthevibecoder.focusdiscipline.ui.theme.Dimens
import java.time.LocalDate

/** The daily review: one day's commitments, what was done, what was missed and why. */
@Composable
fun ReviewRoute(onClose: () -> Unit) {
    val app = LocalContext.current.applicationContext as FocusDisciplineApplication
    val viewModel = viewModel<ReviewViewModel> { ReviewViewModel(app.repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The missed task and day whose reason is being written. The day matters: if Android
    // restarts the app, the box must not reopen over another day of a repeating task.
    var explaining by rememberSaveable { mutableStateOf<String?>(null) }
    val current = state

    ScreenColumn("screen_review") {
        ScreenHeader(
            title = stringResource(R.string.daily_review),
            overline = stringResource(R.string.review_overline),
            trailing = {
                TextButton(
                    onClick = onClose,
                    shape = ControlShape,
                    modifier = Modifier.testTag("close_review"),
                ) { Text(stringResource(R.string.close)) }
            },
        )
        if (current != null) {
            DaySwitcher(
                date = current.review.date,
                today = current.today,
                onPrevious = viewModel::previousDay,
                onNext = viewModel::nextDay,
            )
            Review(
                review = current.review,
                isToday = current.review.date == current.today,
                onExplain = { explaining = reasonKey(it.entry) },
            )
        }
    }

    val target = current?.review?.missed?.firstOrNull { reasonKey(it.entry) == explaining }
    if (target != null) {
        ReasonDialog(
            taskTitle = target.entry.commitment.title,
            current = target.reason,
            onSave = { cause, note ->
                viewModel.saveReason(target.entry, cause, note)
                explaining = null
            },
            onDismiss = { explaining = null },
        )
    }
}

private fun reasonKey(entry: Entry) = "${entry.commitment.id}-${entry.date.toEpochDay()}"

@Composable
private fun DaySwitcher(
    date: LocalDate,
    today: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Panel(padding = PaddingValues()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious, modifier = Modifier.testTag("review_previous")) {
                Icon(
                    painterResource(R.drawable.ic_previous),
                    contentDescription = stringResource(R.string.previous_day),
                )
            }
            Text(
                text = if (date == today) {
                    stringResource(R.string.today_with_date, formatDate(date))
                } else {
                    formatDate(date)
                },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .testTag("review_date"),
            )
            IconButton(
                onClick = onNext,
                enabled = date < today,
                modifier = Modifier.testTag("review_next"),
            ) {
                Icon(
                    painterResource(R.drawable.ic_next),
                    contentDescription = stringResource(R.string.next_day),
                )
            }
        }
    }
}

@Composable
private fun Review(review: DailyReview, isToday: Boolean, onExplain: (MissedItem) -> Unit) {
    if (review.isEmpty) {
        Panel {
            Text(
                text = stringResource(R.string.review_empty_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Muted(stringResource(R.string.review_empty_body))
        }
        return
    }

    Totals(review.execution)

    SectionLabel(stringResource(R.string.status_missed))
    if (review.missed.isEmpty()) {
        Panel {
            Muted(
                stringResource(
                    if (isToday) R.string.nothing_missed_yet else R.string.nothing_missed,
                ),
            )
        }
    } else {
        review.missed.forEach { MissedCard(it, onExplain = { onExplain(it) }) }
    }

    SectionLabel(stringResource(R.string.status_completed))
    if (review.completed.isEmpty()) {
        Panel {
            Muted(
                stringResource(
                    if (isToday) R.string.nothing_completed_yet else R.string.nothing_completed,
                ),
            )
        }
    } else {
        CompletedList(review.completed)
    }

    if (review.moved.isNotEmpty()) {
        Muted(stringResource(R.string.review_moved, review.moved.size))
    }
    if (review.open.isNotEmpty()) {
        Muted(stringResource(R.string.review_open))
    }
}

@Composable
private fun MissedCard(item: MissedItem, onExplain: () -> Unit) {
    val title = item.entry.commitment.title
    val reason = item.reason
    Panel(border = MaterialTheme.colorScheme.tertiary) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("missed_$title")
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Muted(details(item.entry))
            item.entry.movedTo?.let { Muted(stringResource(R.string.moved_to, formatDate(it))) }
            if (reason == null) {
                Muted(stringResource(R.string.no_reason))
            } else {
                Text(
                    text = stringResource(
                        R.string.reason_is,
                        stringResource(causeLabel(reason.cause)),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                )
                if (reason.note.isNotEmpty()) {
                    Text(text = reason.note, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        SecondaryButton(
            text = stringResource(
                if (reason == null) R.string.add_reason else R.string.change_reason,
            ),
            onClick = onExplain,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .testTag("explain_$title"),
        )
    }
}

@Composable
private fun CompletedList(entries: List<Entry>) {
    Panel(padding = PaddingValues(horizontal = Dimens.inner)) {
        entries.forEachIndexed { index, entry ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .testTag("done_${entry.commitment.title}")
                    .semantics(mergeDescendants = true) {},
            ) {
                Text(text = entry.commitment.title, style = MaterialTheme.typography.bodyLarge)
                Muted(details(entry))
                if (wasTickedLate(entry)) Muted(stringResource(R.string.ticked_late))
            }
        }
    }
}

@Composable
private fun Muted(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
