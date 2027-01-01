package com.isaacthevibecoder.focusdiscipline.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.isaacthevibecoder.focusdiscipline.BuildConfig
import com.isaacthevibecoder.focusdiscipline.FocusDisciplineApplication
import com.isaacthevibecoder.focusdiscipline.R
import com.isaacthevibecoder.focusdiscipline.data.TaskType
import com.isaacthevibecoder.focusdiscipline.domain.Entry
import com.isaacthevibecoder.focusdiscipline.domain.Execution
import com.isaacthevibecoder.focusdiscipline.domain.executionOf
import com.isaacthevibecoder.focusdiscipline.domain.nextUp
import com.isaacthevibecoder.focusdiscipline.ui.components.ExecutionBar
import com.isaacthevibecoder.focusdiscipline.ui.components.Panel
import com.isaacthevibecoder.focusdiscipline.ui.components.PrimaryButton
import com.isaacthevibecoder.focusdiscipline.ui.components.ScreenColumn
import com.isaacthevibecoder.focusdiscipline.ui.components.ScreenHeader
import com.isaacthevibecoder.focusdiscipline.ui.components.SecondaryButton
import com.isaacthevibecoder.focusdiscipline.ui.components.SectionLabel
import com.isaacthevibecoder.focusdiscipline.ui.planner.PlannerDay
import com.isaacthevibecoder.focusdiscipline.ui.planner.formatShortDate
import com.isaacthevibecoder.focusdiscipline.ui.planner.formatTime
import com.isaacthevibecoder.focusdiscipline.ui.planner.formatWeekday
import com.isaacthevibecoder.focusdiscipline.ui.theme.ControlShape
import com.isaacthevibecoder.focusdiscipline.ui.theme.Crimson
import com.isaacthevibecoder.focusdiscipline.ui.theme.Dimens
import com.isaacthevibecoder.focusdiscipline.ui.theme.WarmWhite
import java.time.LocalDate

@Composable
private fun rememberOverview(): Overview? {
    val app = LocalContext.current.applicationContext as FocusDisciplineApplication
    val viewModel = viewModel<OverviewViewModel> { OverviewViewModel(app.repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    return state
}

@Composable
fun HomeScreen(onOpenPlanner: () -> Unit, onOpenReview: () -> Unit) {
    val overview = rememberOverview()
    val now = overview?.now

    ScreenColumn("screen_home") {
        ScreenHeader(
            title = stringResource(R.string.today),
            overline = if (now == null) {
                ""
            } else {
                stringResource(greetingFor(now.hour)) + " · " + formatShortDate(now.toLocalDate())
            },
            fullLogo = true,
        )
        if (overview != null) {
            val entries = overview.today.entries
            val execution = executionOf(entries)
            TodayPanel(execution)

            val next = nextUp(entries)
            if (next.isNotEmpty()) {
                SectionLabel(stringResource(R.string.next_up))
                NextUpPanel(next)
            }
            PrimaryButton(
                text = stringResource(
                    if (execution.total == 0) R.string.plan_today else R.string.open_planner,
                ),
                onClick = onOpenPlanner,
                modifier = Modifier
                    .padding(top = Dimens.item)
                    .testTag("open_planner"),
            )
            SecondaryButton(
                text = stringResource(R.string.daily_review),
                onClick = onOpenReview,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_review"),
            )
        }
    }
}

/** The main figure in the app: how much of today has been executed. */
@Composable
private fun TodayPanel(execution: Execution) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = ControlShape,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("panel"),
    ) {
        Column(modifier = Modifier.padding(Dimens.margin)) {
            Text(
                text = stringResource(R.string.todays_execution).uppercase(),
                style = MaterialTheme.typography.labelMedium,
            )
            if (execution.total == 0) {
                Text(
                    text = stringResource(R.string.no_commitments),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Text(
                    text = stringResource(R.string.nothing_today),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                Row(modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)) {
                    Text(
                        text = "${execution.completed}/${execution.total}",
                        style = MaterialTheme.typography.displayMedium,
                        modifier = Modifier
                            .alignByBaseline()
                            .testTag("today_count"),
                    )
                    Text(
                        text = stringResource(R.string.completed_word),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .alignByBaseline()
                            .padding(start = 8.dp),
                    )
                }
                ExecutionBar(
                    completed = execution.completed,
                    missed = execution.missed,
                    open = execution.open,
                    done = WarmWhite,
                    failed = Crimson,
                    waiting = Color.Black.copy(alpha = 0.32f),
                )
                Text(
                    text = if (execution.completed == execution.total) {
                        stringResource(R.string.all_executed)
                    } else {
                        stringResource(R.string.missed_and_open, execution.missed, execution.open)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun NextUpPanel(entries: List<Entry>) {
    Panel(padding = PaddingValues(horizontal = Dimens.inner)) {
        entries.forEachIndexed { index, entry ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp)
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val commitment = entry.commitment
                val time = commitment.time
                Column(modifier = Modifier.width(92.dp)) {
                    Text(
                        text = if (time == null) {
                            stringResource(R.string.type_anytime)
                        } else {
                            formatTime(time)
                        },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    if (commitment.type == TaskType.DEADLINE) {
                        Text(
                            text = stringResource(R.string.deadline_word),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                Text(
                    text = commitment.title,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun ProgressScreen() {
    val overview = rememberOverview()

    ScreenColumn("screen_progress") {
        ScreenHeader(
            title = stringResource(R.string.tab_progress),
            overline = if (overview == null) {
                ""
            } else {
                stringResource(
                    R.string.this_week,
                    formatShortDate(overview.week.first().date),
                    formatShortDate(overview.week.last().date),
                )
            },
        )
        if (overview != null) {
            val week = executionOf(overview.week.flatMap { it.entries })
            Totals(week)
            Rate(week)
            SectionLabel(stringResource(R.string.day_by_day))
            DayByDay(overview.week, overview.now.toLocalDate())
            Text(
                text = stringResource(R.string.progress_limit),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Completed, missed and open side by side, for a week or for one day. */
@Composable
internal fun Totals(execution: Execution) {
    Panel(padding = PaddingValues()) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Total(R.string.status_completed, execution.completed, Modifier.weight(1f))
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Total(
                label = R.string.status_missed,
                value = execution.missed,
                modifier = Modifier.weight(1f),
                alert = execution.missed > 0,
            )
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Total(R.string.open_word, execution.open, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Total(
    @StringRes label: Int,
    value: Int,
    modifier: Modifier,
    alert: Boolean = false,
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 8.dp, vertical = Dimens.inner)
            .testTag("total_$label")
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.headlineMedium,
            color = if (alert) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Rate(week: Execution) {
    val rate = week.rate
    Panel {
        Text(
            text = stringResource(R.string.execution_rate).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = if (rate == null) "—" else "$rate%",
            style = MaterialTheme.typography.displayMedium,
            modifier = Modifier
                .padding(vertical = 8.dp)
                .testTag("week_rate"),
        )
        ExecutionBar(completed = week.completed, missed = week.missed, open = 0)
        Text(
            text = if (rate == null) {
                stringResource(R.string.no_results)
            } else {
                stringResource(R.string.rate_detail, week.completed, week.completed + week.missed)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun DayByDay(week: List<PlannerDay>, today: LocalDate) {
    Panel(padding = PaddingValues(horizontal = Dimens.inner, vertical = 4.dp)) {
        week.forEach { day ->
            val execution = executionOf(day.entries)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatWeekday(day.date),
                    style = if (day.date == today) {
                        MaterialTheme.typography.titleSmall
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    color = if (day.date == today) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.width(52.dp),
                )
                ExecutionBar(
                    completed = execution.completed,
                    missed = execution.missed,
                    open = execution.open,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (execution.total == 0) {
                        "—"
                    } else {
                        "${execution.completed}/${execution.total}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(56.dp),
                )
            }
        }
    }
}

@Composable
fun FocusScreen() {
    ScreenColumn("screen_focus") {
        ScreenHeader(
            title = stringResource(R.string.tab_focus),
            overline = stringResource(R.string.focus_overline),
        )
        Panel(border = MaterialTheme.colorScheme.outline) {
            Surface(
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                color = Color.Transparent,
            ) {
                Text(
                    text = stringResource(R.string.not_available).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Text(
                text = stringResource(R.string.focus_body),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
fun ProfileScreen() {
    ScreenColumn("screen_profile") {
        ScreenHeader(
            title = stringResource(R.string.tab_profile),
            overline = stringResource(R.string.profile_overline),
        )
        SectionLabel(stringResource(R.string.account))
        Panel {
            Text(
                text = stringResource(R.string.account_body),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        SectionLabel(stringResource(R.string.about_title))
        Panel(padding = PaddingValues(horizontal = Dimens.inner)) {
            AboutRow(R.string.about_app_name, stringResource(R.string.app_name_long))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            AboutRow(R.string.about_philosophy, stringResource(R.string.philosophy))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            AboutRow(R.string.about_version, BuildConfig.VERSION_NAME)
        }
    }
}

@Composable
private fun AboutRow(@StringRes label: Int, value: String) {
    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}
