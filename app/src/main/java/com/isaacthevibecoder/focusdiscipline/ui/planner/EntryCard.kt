package com.isaacthevibecoder.focusdiscipline.ui.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.isaacthevibecoder.focusdiscipline.R
import com.isaacthevibecoder.focusdiscipline.data.Priority
import com.isaacthevibecoder.focusdiscipline.data.Repeat
import com.isaacthevibecoder.focusdiscipline.data.Status
import com.isaacthevibecoder.focusdiscipline.data.TaskType
import com.isaacthevibecoder.focusdiscipline.domain.Action
import com.isaacthevibecoder.focusdiscipline.domain.Entry
import com.isaacthevibecoder.focusdiscipline.domain.actionsFor
import com.isaacthevibecoder.focusdiscipline.domain.wasTickedLate
import com.isaacthevibecoder.focusdiscipline.ui.components.SecondaryButton
import com.isaacthevibecoder.focusdiscipline.ui.theme.ControlShape
import java.time.LocalDate

/** One task. Tapping it shows the description and what can be done with it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntryCard(
    entry: Entry,
    today: LocalDate,
    expanded: Boolean,
    onToggle: () -> Unit,
    onAction: (Action) -> Unit,
) {
    val commitment = entry.commitment
    val actions = actionsFor(entry, today)
    val done = entry.status == Status.COMPLETED
    val tickLabel = stringResource(R.string.tick_task, commitment.title)

    val colors = MaterialTheme.colorScheme
    // The edge of each card shows where the commitment stands.
    val edge = when (entry.status) {
        Status.COMPLETED -> colors.onSurface
        Status.MISSED, Status.IN_PROGRESS -> colors.tertiary
        Status.TODO, Status.RESCHEDULED -> colors.outlineVariant
    }

    Surface(
        onClick = onToggle,
        color = colors.surfaceContainer,
        shape = ControlShape,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("entry_${commitment.title}"),
    ) {
        Column(
            modifier = Modifier
                .drawBehind { drawRect(edge, size = Size(4.dp.toPx(), size.height)) }
                .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = done,
                    onCheckedChange = { onAction(if (done) Action.UNDO else Action.COMPLETE) },
                    enabled = if (done) Action.UNDO in actions else Action.COMPLETE in actions,
                    modifier = Modifier
                        .testTag("check_${commitment.title}")
                        .semantics { contentDescription = tickLabel },
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = commitment.title,
                        style = MaterialTheme.typography.titleMedium,
                        textDecoration = if (done) TextDecoration.LineThrough else null,
                    )
                    Text(
                        text = details(entry),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (commitment.priority == Priority.HIGH) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                StatusLabel(entry.status)
            }

            Column(
                modifier = Modifier.padding(start = 48.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                entry.movedTo?.let { Note(stringResource(R.string.moved_to, formatDate(it))) }
                commitment.movedFromDate?.let {
                    Note(stringResource(R.string.moved_from, formatDate(it)))
                }
                if (wasTickedLate(entry)) Note(stringResource(R.string.ticked_late))

                if (expanded) {
                    if (commitment.description.isNotBlank()) {
                        Text(commitment.description, style = MaterialTheme.typography.bodyMedium)
                    }
                    commitment.reminder?.let {
                        Note(stringResource(R.string.reminder_at, formatTime(it)))
                    }
                    if (actions.isEmpty()) {
                        Note(stringResource(R.string.locked_history))
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        actions.forEach { action ->
                            SecondaryButton(
                                text = stringResource(actionLabel(action)),
                                onClick = { onAction(action) },
                                modifier = Modifier.testTag("action_${action.name}"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun details(entry: Entry): String {
    val commitment = entry.commitment
    val time = commitment.time
    val kind = when {
        commitment.type == TaskType.SCHEDULED && time != null -> formatTime(time)
        commitment.type == TaskType.DEADLINE && time != null ->
            stringResource(R.string.due_by, formatTime(time))
        else -> stringResource(R.string.type_anytime)
    }
    val priority = stringResource(
        when (commitment.priority) {
            Priority.LOW -> R.string.priority_low_full
            Priority.MEDIUM -> R.string.priority_medium_full
            Priority.HIGH -> R.string.priority_high_full
        },
    )
    val repeat = when (commitment.repeat) {
        Repeat.NONE -> null
        Repeat.DAILY -> stringResource(R.string.repeat_daily)
        Repeat.WEEKLY -> stringResource(R.string.repeat_weekly)
        Repeat.SELECTED_DAYS -> stringResource(R.string.repeat_selected)
    }
    return listOfNotNull(kind, priority, repeat).joinToString(" · ")
}

@Composable
private fun Note(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun StatusLabel(status: Status) {
    val colors = MaterialTheme.colorScheme
    val (fill, ink, line) = when (status) {
        Status.COMPLETED -> Triple(
            colors.primaryContainer,
            colors.onPrimaryContainer,
            colors.primaryContainer,
        )
        Status.MISSED -> Triple(colors.tertiary, colors.onTertiary, colors.tertiary)
        Status.IN_PROGRESS -> Triple(Color.Transparent, colors.onSurface, colors.tertiary)
        Status.TODO -> Triple(Color.Transparent, colors.onSurfaceVariant, colors.outline)
        Status.RESCHEDULED -> Triple(
            colors.surfaceVariant,
            colors.onSurfaceVariant,
            colors.surfaceVariant,
        )
    }
    val label = stringResource(
        when (status) {
            Status.TODO -> R.string.status_todo
            Status.IN_PROGRESS -> R.string.status_in_progress
            Status.COMPLETED -> R.string.status_completed
            Status.MISSED -> R.string.status_missed
            Status.RESCHEDULED -> R.string.status_rescheduled
        },
    )
    Surface(
        color = fill,
        contentColor = ink,
        border = BorderStroke(1.dp, line),
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

private fun actionLabel(action: Action): Int = when (action) {
    Action.COMPLETE -> R.string.action_done
    Action.START -> R.string.action_start
    Action.MARK_MISSED -> R.string.action_missed
    Action.UNDO -> R.string.action_undo
    Action.RESCHEDULE -> R.string.action_reschedule
    Action.EDIT -> R.string.action_edit
    Action.DELETE -> R.string.action_delete
}
