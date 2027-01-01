package com.isaacthevibecoder.focusdiscipline.ui.review

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.isaacthevibecoder.focusdiscipline.R
import com.isaacthevibecoder.focusdiscipline.data.MissCause
import com.isaacthevibecoder.focusdiscipline.data.MissReason
import com.isaacthevibecoder.focusdiscipline.domain.NOTE_LIMIT
import com.isaacthevibecoder.focusdiscipline.ui.components.FdxChip
import com.isaacthevibecoder.focusdiscipline.ui.theme.ControlShape

@StringRes
fun causeLabel(cause: MissCause): Int = when (cause) {
    MissCause.NO_TIME -> R.string.cause_no_time
    MissCause.FORGOT -> R.string.cause_forgot
    MissCause.PUT_OFF -> R.string.cause_put_off
    MissCause.TOO_TIRED -> R.string.cause_too_tired
    MissCause.URGENT -> R.string.cause_urgent
    MissCause.OTHER -> R.string.cause_other
}

/** Asks why a commitment was missed: one cause, and a note if the user wants one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReasonDialog(
    taskTitle: String,
    current: MissReason?,
    onSave: (MissCause, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var cause by rememberSaveable { mutableStateOf(current?.cause) }
    var note by rememberSaveable { mutableStateOf(current?.note.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reason_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(taskTitle, style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MissCause.entries.forEach { option ->
                        FdxChip(
                            selected = cause == option,
                            label = stringResource(causeLabel(option)),
                            onClick = { cause = option },
                            modifier = Modifier.testTag("cause_${option.name}"),
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(NOTE_LIMIT) },
                    label = { Text(stringResource(R.string.reason_note)) },
                    shape = ControlShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reason_note"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { cause?.let { onSave(it, note) } },
                enabled = cause != null,
                modifier = Modifier.testTag("save_reason"),
            ) { Text(stringResource(R.string.save_reason)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
