package io.github.rch40.luckyslake.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.domain.SwimSource
import io.github.rch40.luckyslake.domain.localDate

/**
 * One log, laid out like a luckysapp.com history entry:
 * date, then crossings / health / time, weather / water temp / water quality, and stroke.
 */
@Composable
fun SwimCard(swim: Swim, modifier: Modifier = Modifier, swimmerName: String? = null, onEdit: (() -> Unit)? = null) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(formatDate(swim.localDate()), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    if (swimmerName != null) Text(swimmerName.uppercase(), style = MaterialTheme.typography.labelMedium)
                }
                if (onEdit != null) TextButton(onClick = onEdit) { Text("EDIT") }
            }
            Row {
                Cell("CROSSINGS", Modifier.weight(1f)) { Value(swim.crossings.toString()) }
                Cell("HEALTH", Modifier.weight(1f)) {
                    swim.health?.let { Icon(healthIcon(it), it.label, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary) } ?: Value("–")
                }
                Cell("TIME", Modifier.weight(1f)) { Value(formatClock(swim.durationMillis / 1000)) }
            }
            Row {
                Cell("WEATHER", Modifier.weight(1f)) {
                    swim.weather?.let { Icon(weatherIcon(it), it.label, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary) } ?: Value("–")
                }
                Cell("WATER TEMP", Modifier.weight(1f)) { Value(swim.waterTempF?.toString() ?: "–") }
                Cell("WATER QUALITY", Modifier.weight(1f)) { Value(swim.waterQuality?.name ?: "–") }
            }
            Row {
                Cell("STROKE", Modifier.weight(1f)) { Value(swim.stroke?.label?.uppercase() ?: "–") }
                Cell("SOURCE", Modifier.weight(2f)) { Value(sourceLabel(swim)) }
            }
            if (swim.notes.isNotBlank()) Text(swim.notes, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Cell(label: String, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

@Composable
private fun Value(text: String) = Text(text, style = MaterialTheme.typography.titleMedium)

private fun sourceLabel(swim: Swim): String {
    val source = when (swim.source) {
        SwimSource.MANUAL -> "LOGGED BY HAND"
        SwimSource.HEALTH_CONNECT -> "FROM WATCH, CONFIRMED"
        SwimSource.STRAVA -> "FROM STRAVA, CONFIRMED"
    }
    return when {
        !swim.locationConfirmed -> "$source · NO GPS, TAP EDIT TO CONFIRM"
        swim.edited -> "$source · EDITED"
        else -> source
    }
}
