package io.github.rch40.luckyslake.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.domain.SwimSource

@Composable
fun SwimsScreen(
    swims: List<Swim>,
    stravaConnected: Boolean,
    syncing: Boolean,
    onImport: () -> Unit,
    onStrava: () -> Unit,
    onDisconnectStrava: () -> Unit,
    onOpen: (Swim) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            val total = swims.sumOf { it.crossings }
            Text("$total crossings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("${swims.size} swims logged at Lake Cane", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.padding(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onImport) {
                    Icon(Icons.Default.Sync, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Health Connect")
                }
                OutlinedButton(onClick = onStrava, enabled = !syncing) {
                    Icon(Icons.Default.Sync, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (stravaConnected) "Sync Strava" else "Connect Strava")
                }
            }
            if (stravaConnected) {
                androidx.compose.material3.TextButton(onClick = onDisconnectStrava) { Text("Disconnect Strava") }
            }
        }
        if (swims.isEmpty()) {
            item {
                Text(
                    "No swims yet. Import them from your watch through Health Connect, or tap + to log one.",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
        }
        items(swims, key = { it.id }) { swim -> SwimCard(swim, onClick = { onOpen(swim) }) }
    }
}

@Composable
private fun SwimCard(swim: Swim, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatStart(swim.startMillis), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    "${swim.crossings} ✕",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
            // Manual swims are logged in crossings only, so distance and pace only show for imports.
            val details = buildList {
                if (swim.source != SwimSource.MANUAL) add(formatDistance(swim.distanceMeters))
                if (swim.durationMillis > 0) add(formatDuration(swim.durationMillis))
                if (swim.source != SwimSource.MANUAL) add(formatPace(swim.durationMillis, swim.distanceMeters))
                add(swim.stroke.label)
            }
            Text(details.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
            if (swim.weatherSummary.isNotBlank()) {
                Text(swim.weatherSummary, style = MaterialTheme.typography.bodySmall)
            }
            if (swim.notes.isNotBlank()) {
                Text(swim.notes, style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = onClick, label = { Text(sourceLabel(swim.source)) })
                if (swim.edited) AssistChip(onClick = onClick, label = { Text("Edited") })
                if (!swim.locationConfirmed) {
                    AssistChip(
                        onClick = onClick,
                        label = { Text("No GPS: confirm") },
                        leadingIcon = { Icon(Icons.Default.Warning, contentDescription = null) },
                    )
                }
            }
        }
    }
}

private fun sourceLabel(source: SwimSource) = when (source) {
    SwimSource.MANUAL -> "Manual"
    SwimSource.HEALTH_CONNECT -> "Health Connect"
    SwimSource.STRAVA -> "Strava"
}
