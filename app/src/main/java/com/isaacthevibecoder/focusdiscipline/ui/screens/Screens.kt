package com.isaacthevibecoder.focusdiscipline.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.isaacthevibecoder.focusdiscipline.R
import com.isaacthevibecoder.focusdiscipline.ui.navigation.Destination
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen() {
    val now = remember { LocalDateTime.now() }
    val date = remember(now) { now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")) }

    ScreenColumn(Destination.HOME) {
        Header(title = stringResource(greetingFor(now.hour)), subtitle = date)
        InfoCard(
            title = stringResource(R.string.motto_title),
            body = stringResource(R.string.motto),
        )
        InfoCard(
            title = stringResource(R.string.coming_soon),
            body = stringResource(Destination.HOME.summary),
        )
    }
}

@Composable
fun PlaceholderScreen(destination: Destination) {
    ScreenColumn(destination) {
        Header(title = stringResource(destination.label))
        InfoCard(
            title = stringResource(R.string.coming_soon),
            body = stringResource(destination.summary),
        )
    }
}

@Composable
private fun ScreenColumn(destination: Destination, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_${destination.route}")
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        content()
    }
}

@Composable
private fun Header(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
            Text(text = body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
