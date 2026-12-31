package com.isaacthevibecoder.focusdiscipline.ui.planner

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.isaacthevibecoder.focusdiscipline.R
import com.isaacthevibecoder.focusdiscipline.data.Priority
import com.isaacthevibecoder.focusdiscipline.data.Repeat
import com.isaacthevibecoder.focusdiscipline.data.TaskType
import com.isaacthevibecoder.focusdiscipline.domain.Draft
import com.isaacthevibecoder.focusdiscipline.domain.DraftProblem
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle

private enum class Picking { DATE, TIME, REMINDER }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskForm(
    editor: Editor,
    today: LocalDate,
    onChange: (Draft) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    val draft = editor.draft
    val editing = editor.editing != null
    var picking by remember { mutableStateOf<Picking?>(null) }

    val context = LocalContext.current
    var notificationsDenied by remember { mutableStateOf(false) }
    val askToNotify = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> notificationsDenied = !granted }

    BackHandler(onBack = onCancel)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(if (editing) R.string.edit_task else R.string.new_task),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
        }

        OutlinedTextField(
            value = draft.title,
            onValueChange = { onChange(draft.copy(title = it.take(80))) },
            label = { Text(stringResource(R.string.field_title)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            isError = editor.problem == DraftProblem.NO_TITLE,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("field_title"),
        )
        OutlinedTextField(
            value = draft.description,
            onValueChange = { onChange(draft.copy(description = it.take(500))) },
            label = { Text(stringResource(R.string.field_description)) },
            minLines = 2,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )

        Label(R.string.field_type)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TaskType.entries.forEach { type ->
                FilterChip(
                    selected = draft.type == type,
                    onClick = { onChange(draft.copy(type = type)) },
                    label = { Text(stringResource(typeLabel(type))) },
                    modifier = Modifier.testTag("type_${type.name}"),
                )
            }
        }
        Hint(stringResource(typeHint(draft.type)))

        Label(R.string.field_date)
        OutlinedButton(onClick = { picking = Picking.DATE }, enabled = !editing) {
            Text(formatDate(draft.date))
        }
        if (editing) {
            Hint(stringResource(R.string.date_locked))
        } else if (draft.date < today) {
            Hint(stringResource(R.string.past_date))
        }

        draft.time?.let { time ->
            Label(
                if (draft.type == TaskType.DEADLINE) R.string.field_due else R.string.field_start,
            )
            OutlinedButton(onClick = { picking = Picking.TIME }) { Text(formatTime(time)) }
        }

        Label(R.string.field_priority)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Priority.entries.forEach { priority ->
                FilterChip(
                    selected = draft.priority == priority,
                    onClick = { onChange(draft.copy(priority = priority)) },
                    label = { Text(stringResource(priorityLabel(priority))) },
                )
            }
        }

        Label(R.string.field_repeat)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Repeat.entries.forEach { repeat ->
                FilterChip(
                    selected = draft.repeat == repeat,
                    onClick = { onChange(draft.copy(repeat = repeat)) },
                    label = { Text(stringResource(repeatLabel(repeat))) },
                    modifier = Modifier.testTag("repeat_${repeat.name}"),
                )
            }
        }
        if (draft.repeat == Repeat.SELECTED_DAYS) {
            val locale = LocalConfiguration.current.locales[0]
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DayOfWeek.values().forEach { day ->
                    val selected = day in draft.days
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val days = if (selected) draft.days - day else draft.days + day
                            onChange(draft.copy(days = days))
                        },
                        label = { Text(day.getDisplayName(TextStyle.SHORT, locale)) },
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.field_reminder),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            val switchLabel = stringResource(R.string.field_reminder)
            Switch(
                checked = draft.remind,
                onCheckedChange = { on ->
                    onChange(
                        draft.copy(
                            remind = on,
                            reminderTime = if (on) draft.suggestedReminder() else draft.reminderTime,
                        ),
                    )
                    if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        askToNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                modifier = Modifier.semantics { contentDescription = switchLabel },
            )
        }
        if (draft.remind) {
            OutlinedButton(onClick = { picking = Picking.REMINDER }) {
                Text(stringResource(R.string.remind_at, formatTime(draft.reminderTime)))
            }
            if (notificationsDenied) Hint(stringResource(R.string.notifications_off))
        }

        editor.problem?.let {
            Text(
                text = stringResource(problemText(it)),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Button(
            onClick = onSave,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("save_task"),
        ) {
            Text(stringResource(R.string.save))
        }
    }

    when (picking) {
        Picking.DATE -> DateDialog(
            initial = draft.date,
            onPick = { onChange(draft.copy(date = it)) },
            onDismiss = { picking = null },
        )
        Picking.TIME -> TimeDialog(
            initial = draft.time ?: draft.startTime,
            onPick = {
                onChange(
                    if (draft.type == TaskType.DEADLINE) {
                        draft.copy(dueTime = it)
                    } else {
                        draft.copy(startTime = it)
                    },
                )
            },
            onDismiss = { picking = null },
        )
        Picking.REMINDER -> TimeDialog(
            initial = draft.reminderTime,
            onPick = { onChange(draft.copy(reminderTime = it)) },
            onDismiss = { picking = null },
        )
        null -> Unit
    }
}

@Composable
private fun Label(text: Int) {
    Text(stringResource(text), style = MaterialTheme.typography.titleSmall)
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun typeLabel(type: TaskType) = when (type) {
    TaskType.SCHEDULED -> R.string.type_scheduled
    TaskType.DEADLINE -> R.string.type_deadline
    TaskType.ANYTIME -> R.string.type_anytime
}

private fun typeHint(type: TaskType) = when (type) {
    TaskType.SCHEDULED -> R.string.hint_scheduled
    TaskType.DEADLINE -> R.string.hint_deadline
    TaskType.ANYTIME -> R.string.hint_anytime
}

private fun priorityLabel(priority: Priority) = when (priority) {
    Priority.LOW -> R.string.priority_low
    Priority.MEDIUM -> R.string.priority_medium
    Priority.HIGH -> R.string.priority_high
}

private fun repeatLabel(repeat: Repeat) = when (repeat) {
    Repeat.NONE -> R.string.repeat_never
    Repeat.DAILY -> R.string.repeat_daily
    Repeat.WEEKLY -> R.string.repeat_weekly
    Repeat.SELECTED_DAYS -> R.string.repeat_selected
}

private fun problemText(problem: DraftProblem) = when (problem) {
    DraftProblem.NO_TITLE -> R.string.problem_title
    DraftProblem.NO_DAYS -> R.string.problem_days
    DraftProblem.DEADLINE_PASSED -> R.string.problem_deadline
    DraftProblem.REMINDER_PASSED -> R.string.problem_reminder
}
