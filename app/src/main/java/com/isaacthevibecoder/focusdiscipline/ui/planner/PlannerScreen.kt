package com.isaacthevibecoder.focusdiscipline.ui.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.isaacthevibecoder.focusdiscipline.FocusDisciplineApplication
import com.isaacthevibecoder.focusdiscipline.R
import com.isaacthevibecoder.focusdiscipline.data.Status
import com.isaacthevibecoder.focusdiscipline.domain.Action
import com.isaacthevibecoder.focusdiscipline.domain.Entry
import java.time.LocalDate

@Composable
fun PlannerRoute() {
    val app = LocalContext.current.applicationContext as FocusDisciplineApplication
    val viewModel = viewModel<PlannerViewModel> { PlannerViewModel(app.repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_planner"),
    ) {
        val editor = viewModel.editor
        if (editor != null) {
            TaskForm(
                editor = editor,
                today = state.today,
                onChange = viewModel::change,
                onSave = viewModel::save,
                onCancel = viewModel::closeEditor,
            )
        } else {
            PlannerScreen(state, viewModel)
        }
    }
}

@Composable
private fun PlannerScreen(state: PlannerState, viewModel: PlannerViewModel) {
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    var moving by remember { mutableStateOf<Entry?>(null) }
    var deleting by remember { mutableStateOf<Entry?>(null) }

    val card: @Composable (Entry) -> Unit = { entry ->
        val key = entryKey(entry)
        EntryCard(
            entry = entry,
            today = state.today,
            expanded = expanded == key,
            onToggle = { expanded = if (expanded == key) null else key },
            onAction = { action ->
                when (action) {
                    Action.COMPLETE -> viewModel.setStatus(entry, Status.COMPLETED)
                    Action.START -> viewModel.setStatus(entry, Status.IN_PROGRESS)
                    Action.MARK_MISSED -> viewModel.setStatus(entry, Status.MISSED)
                    Action.UNDO -> viewModel.setStatus(entry, Status.TODO)
                    Action.RESCHEDULE -> moving = entry
                    Action.EDIT -> viewModel.edit(entry)
                    Action.DELETE -> deleting = entry
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("planner_list"),
        // Extra space at the bottom so the Add button never hides the last task.
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") { PlannerHeader(state, viewModel) }

        if (state.mode == PlannerMode.DAY) {
            state.days.firstOrNull()?.let { day ->
                if (day.entries.isEmpty()) {
                    item(key = "empty") { EmptyDay() }
                } else {
                    item(key = "summary") { Summary(day.entries) }
                    items(day.entries, key = { entryKey(it) }) { card(it) }
                }
            }
        } else {
            state.days.forEach { day ->
                item(key = "day-${day.date.toEpochDay()}") {
                    WeekDayHeader(
                        day = day,
                        isToday = day.date == state.today,
                        onOpen = {
                            viewModel.select(day.date)
                            viewModel.show(PlannerMode.DAY)
                        },
                        onAdd = { viewModel.newTask(day.date) },
                    )
                }
                items(day.entries, key = { entryKey(it) }) { card(it) }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ExtendedFloatingActionButton(
            onClick = { viewModel.newTask(state.selected) },
            icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
            text = { Text(stringResource(R.string.add_task)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_task"),
        )
    }

    moving?.let { entry ->
        RescheduleDialog(
            entry = entry,
            now = state.now,
            onMove = { date, time ->
                viewModel.reschedule(entry, date, time)
                moving = null
            },
            onDismiss = { moving = null },
        )
    }

    deleting?.let { entry ->
        DeleteDialog(
            entry = entry,
            onDelete = {
                viewModel.delete(entry)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }
}

private fun entryKey(entry: Entry) = "${entry.commitment.id}-${entry.date.toEpochDay()}"

@Composable
private fun PlannerHeader(state: PlannerState, viewModel: PlannerViewModel) {
    var picking by remember { mutableStateOf(false) }
    val dates = state.days.map { it.date }
    val label = if (state.mode == PlannerMode.WEEK && dates.size == 7) {
        "${formatShortDate(dates.first())} – ${formatShortDate(dates.last())}"
    } else {
        formatDate(state.selected)
    }
    val showingToday = state.today in dates

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.tab_planner),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.mode == PlannerMode.DAY,
                onClick = { viewModel.show(PlannerMode.DAY) },
                label = { Text(stringResource(R.string.mode_day)) },
                modifier = Modifier.testTag("mode_day"),
            )
            FilterChip(
                selected = state.mode == PlannerMode.WEEK,
                onClick = { viewModel.show(PlannerMode.WEEK) },
                label = { Text(stringResource(R.string.mode_week)) },
                modifier = Modifier.testTag("mode_week"),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { viewModel.move(-1) },
                modifier = Modifier.testTag("previous_period"),
            ) {
                Icon(
                    painterResource(R.drawable.ic_previous),
                    contentDescription = stringResource(R.string.previous),
                )
            }
            TextButton(onClick = { picking = true }, modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
            }
            IconButton(
                onClick = { viewModel.move(1) },
                modifier = Modifier.testTag("next_period"),
            ) {
                Icon(
                    painterResource(R.drawable.ic_next),
                    contentDescription = stringResource(R.string.next),
                )
            }
            if (!showingToday) {
                TextButton(onClick = { viewModel.select(state.today) }) {
                    Text(stringResource(R.string.today))
                }
            }
        }
    }

    if (picking) {
        DateDialog(
            initial = state.selected,
            onPick = viewModel::select,
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun Summary(entries: List<Entry>) {
    // A task moved in advance is not counted. A missed one is, even after it moves.
    val counted = entries.filter { it.status != Status.RESCHEDULED }
    val done = counted.count { it.status == Status.COMPLETED }
    Text(
        text = stringResource(R.string.day_summary, done, counted.size),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun EmptyDay() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
            Text(
                text = stringResource(R.string.empty_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun WeekDayHeader(
    day: PlannerDay,
    isToday: Boolean,
    onOpen: () -> Unit,
    onAdd: () -> Unit,
) {
    val date: LocalDate = day.date
    val name = if (isToday) {
        stringResource(R.string.today_with_date, formatDate(date))
    } else {
        formatDate(date)
    }
    val counted = day.entries.filter { it.status != Status.RESCHEDULED }
    val detail = if (day.entries.isEmpty()) {
        stringResource(R.string.nothing_planned)
    } else {
        stringResource(
            R.string.day_summary,
            counted.count { it.status == Status.COMPLETED },
            counted.size,
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .testTag("day_${date.toEpochDay()}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onOpen, modifier = Modifier.weight(1f)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = onAdd) {
            Icon(
                painterResource(R.drawable.ic_add),
                contentDescription = stringResource(R.string.add_on, formatDate(date)),
            )
        }
    }
}
