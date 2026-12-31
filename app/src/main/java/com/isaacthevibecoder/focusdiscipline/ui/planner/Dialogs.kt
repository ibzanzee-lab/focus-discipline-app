package com.isaacthevibecoder.focusdiscipline.ui.planner

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.isaacthevibecoder.focusdiscipline.R
import com.isaacthevibecoder.focusdiscipline.data.Repeat
import com.isaacthevibecoder.focusdiscipline.data.TaskType
import com.isaacthevibecoder.focusdiscipline.domain.Entry
import com.isaacthevibecoder.focusdiscipline.ui.components.FdxChip
import com.isaacthevibecoder.focusdiscipline.ui.components.SecondaryButton
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    // The date picker counts in UTC, so convert both ways in UTC to keep the same day.
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let {
                        onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    onDismiss()
                },
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(initial: LocalTime, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute,
        is24Hour = DateFormat.is24HourFormat(LocalContext.current),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onPick(LocalTime.of(state.hour, state.minute))
                    onDismiss()
                },
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
        text = { TimePicker(state = state) },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RescheduleDialog(
    entry: Entry,
    now: LocalDateTime,
    onMove: (LocalDate, LocalTime?) -> Unit,
    onDismiss: () -> Unit,
) {
    val today = now.toLocalDate()
    var date by remember { mutableStateOf(today.plusDays(1)) }
    var time by remember { mutableStateOf(entry.commitment.time) }
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }

    val tooEarly = date < today
    val deadlinePassed = entry.commitment.type == TaskType.DEADLINE &&
        time?.let { date.atTime(it) <= now } == true

    val choices = listOf(
        Triple("move_today", R.string.today, today),
        Triple("move_tomorrow", R.string.tomorrow, today.plusDays(1)),
        Triple("move_week", R.string.in_a_week, today.plusWeeks(1)),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reschedule_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.reschedule_body))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    choices.forEach { (tag, label, choice) ->
                        FdxChip(
                            selected = date == choice,
                            label = stringResource(label),
                            onClick = { date = choice },
                            modifier = Modifier.testTag(tag),
                        )
                    }
                }
                SecondaryButton(
                    text = formatDate(date),
                    onClick = { pickingDate = true },
                    modifier = Modifier.fillMaxWidth(),
                )
                time?.let {
                    SecondaryButton(
                        text = formatTime(it),
                        onClick = { pickingTime = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (tooEarly) {
                    Text(
                        stringResource(R.string.problem_move_past),
                        color = MaterialTheme.colorScheme.error,
                    )
                } else if (deadlinePassed) {
                    Text(
                        stringResource(R.string.problem_deadline),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onMove(date, time) },
                enabled = !tooEarly && !deadlinePassed,
                modifier = Modifier.testTag("confirm_move"),
            ) { Text(stringResource(R.string.move)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )

    if (pickingDate) {
        DateDialog(initial = date, onPick = { date = it }, onDismiss = { pickingDate = false })
    }
    if (pickingTime) {
        TimeDialog(
            initial = time ?: LocalTime.of(9, 0),
            onPick = { time = it },
            onDismiss = { pickingTime = false },
        )
    }
}

@Composable
fun DeleteDialog(entry: Entry, onDelete: () -> Unit, onDismiss: () -> Unit) {
    val repeats = entry.commitment.repeat != Repeat.NONE
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_title, entry.commitment.title)) },
        text = {
            Text(
                stringResource(if (repeats) R.string.delete_repeating else R.string.delete_once),
            )
        },
        confirmButton = {
            TextButton(onClick = onDelete, modifier = Modifier.testTag("confirm_delete")) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
