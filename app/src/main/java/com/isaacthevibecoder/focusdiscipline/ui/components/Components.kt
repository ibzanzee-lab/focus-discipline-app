package com.isaacthevibecoder.focusdiscipline.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.isaacthevibecoder.focusdiscipline.ui.theme.ControlShape
import com.isaacthevibecoder.focusdiscipline.ui.theme.Dimens

/** A scrolling screen on the shared margins. */
@Composable
fun ScreenColumn(tag: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag(tag)
            .verticalScroll(rememberScrollState())
            .padding(start = Dimens.margin, end = Dimens.margin, bottom = Dimens.section),
        verticalArrangement = Arrangement.spacedBy(Dimens.item),
        content = content,
    )
}

/**
 * Every tab starts the same way: the logo, then a small label and the screen title, always
 * at the same height. [trailing] sits on the title's line.
 */
@Composable
fun ScreenHeader(
    title: String,
    overline: String,
    modifier: Modifier = Modifier,
    fullLogo: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier.height(Dimens.topBar),
            contentAlignment = Alignment.CenterStart,
        ) {
            FdxLogo(full = fullLogo)
        }
        Text(
            text = overline.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 8.dp)
                .testTag("screen_overline"),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier
                    .weight(1f)
                    .testTag("screen_title")
                    .semantics { heading() },
            )
            trailing?.invoke()
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(top = 12.dp)
            .semantics { heading() },
    )
}

/** The one kind of box: flat, thin border, small corners. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    border: Color = MaterialTheme.colorScheme.outlineVariant,
    padding: PaddingValues = PaddingValues(Dimens.inner),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = color,
        shape = ControlShape,
        border = BorderStroke(1.dp, border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("panel"),
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

/** One block per commitment, so progress can be counted at a glance. */
@Composable
fun ExecutionBar(
    completed: Int,
    missed: Int,
    open: Int,
    modifier: Modifier = Modifier,
    done: Color = MaterialTheme.colorScheme.onSurface,
    failed: Color = MaterialTheme.colorScheme.tertiary,
    waiting: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    val blocks = List(completed) { done } + List(missed) { failed } + List(open) { waiting }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp),
        horizontalArrangement = Arrangement.spacedBy(if (blocks.size > 20) 1.dp else 3.dp),
    ) {
        blocks.ifEmpty { listOf(waiting) }.forEach { colour ->
            Box(
                Modifier
                    .weight(1f)
                    .height(8.dp)
                    .background(colour),
            )
        }
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        shape = ControlShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.control),
    ) {
        Text(text)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = ControlShape,
        modifier = modifier.heightIn(min = Dimens.control),
    ) {
        Text(text)
    }
}

@Composable
fun FdxChip(selected: Boolean, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = modifier,
    )
}
