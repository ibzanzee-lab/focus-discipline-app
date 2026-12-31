package com.isaacthevibecoder.focusdiscipline.ui.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.isaacthevibecoder.focusdiscipline.FocusDisciplineApplication
import com.isaacthevibecoder.focusdiscipline.R
import com.isaacthevibecoder.focusdiscipline.data.Status
import com.isaacthevibecoder.focusdiscipline.domain.Action
import com.isaacthevibecoder.focusdiscipline.domain.Entry
import com.isaacthevibecoder.focusdiscipline.domain.executionOf
import com.isaacthevibecoder.focusdiscipline.ui.components.ExecutionBar
import com.isaacthevibecoder.focusdiscipline.ui.components.Panel
import com.isaacthevibecoder.focusdiscipline.ui.components.ScreenHeader
import com.isaacthevibecoder.focusdiscipline.ui.theme.ControlShape
import com.isaacthevibecoder.focusdiscipline.ui.theme.Dimens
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
        contentPadding = PaddingValues(
            start = Dimens.margin,
            end = Dimens.margin,
            bottom = 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(Dimens.item),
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
            shape = ControlShape,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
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

    Column(verticalArrangement = Arrangement.spacedBy(Dimens.item)) {
        ScreenHeader(
            title = stringResource(R.string.tab_planner),
            overline = stringResource(R.string.planner_overline),
            trailing = { ModeSwitch(state.mode, viewModel::show) },
        )
        Panel(padding = PaddingValues()) {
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
                TextButton(
                    onClick = { picking = true },
                    shape = ControlShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }
                if (!showingToday) {
                    TextButton(onClick = { viewModel.select(state.today) }, shape = ControlShape) {
                        Text(stringResource(R.string.today))
                    }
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

/** Day or week, as two joined blocks. */
@Composable
private fun ModeSwitch(mode: PlannerMode, onShow: (PlannerMode) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = ControlShape,
        border = BorderStroke(1.dp, colors.outline),
        color = colors.surfaceContainer,
    ) {
        Row(modifier = Modifier.selectableGroup()) {
            PlannerMode.entries.forEach { option ->
                val selected = option == mode
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .background(if (selected) colors.primaryContainer else Color.Transparent)
                        .selectable(selected = selected, role = Role.Tab) { onShow(option) }
                        .heightIn(min = 44.dp)
                        .widthIn(min = 68.dp)
                        .padding(horizontal = 12.dp)
                        .testTag("mode_${option.name.lowercase()}"),
                ) {
                    Text(
                        text = stringResource(
                            if (option == PlannerMode.DAY) R.string.mode_day else R.string.mode_week,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun Summary(entries: List<Entry>) {
    val execution = executionOf(entries)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.day_summary, execution.completed, execution.total),
            style = MaterialTheme.typography.titleSmall,
        )
        ExecutionBar(execution.completed, execution.missed, execution.open)
    }
}

@Composable
private fun EmptyDay() {
    Panel {
        Text(
            text = stringResource(R.string.empty_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
    val execution = executionOf(day.entries)
    val detail = if (day.entries.isEmpty()) {
        stringResource(R.string.nothing_planned)
    } else {
        stringResource(R.string.day_summary, execution.completed, execution.total)
    }

    Column(modifier = Modifier.testTag("day_${date.toEpochDay()}")) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // No button padding, so dates line up with everything else on the margin.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onOpen),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isToday) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onAdd) {
                Icon(
                    painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.add_on, formatDate(date)),
                )
            }
        }
    }
}
