package io.github.rch40.luckyslake.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.rch40.luckyslake.domain.SwimRating
import java.util.Locale

/** Live Lake Cane conditions for the dashboard. Tap to refresh. */
@Composable
fun ConditionsCard(state: ConditionsState, onRefresh: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth().clickable(onClick = onRefresh)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("LAKE CANE NOW", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                if (state is ConditionsState.Loaded) {
                    val rating = state.conditions.rating
                    Text(rating.label.uppercase(Locale.US), color = ratingColor(rating), fontWeight = FontWeight.Bold)
                }
            }
            when (state) {
                ConditionsState.Loading -> CircularProgressIndicator()
                is ConditionsState.Failed -> Text("Couldn't load conditions. Tap to retry.")
                is ConditionsState.Loaded -> {
                    val c = state.conditions
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Stat("AIR", "${c.airTempF.toInt()}°", Modifier.weight(1f))
                        Stat(if (c.waterTempMeasured) "WATER" else "WATER EST.", "${c.waterTempF.toInt()}°", Modifier.weight(1f))
                        Stat("WIND", "${c.windMph.toInt()} mph", Modifier.weight(1f))
                        Stat("UV", String.format(Locale.US, "%.0f", c.uvIndex), Modifier.weight(1f))
                    }
                    Text(
                        "${c.rating.detail} Sky: ${c.description}. " + (
                            c.sensor?.let { "Water temperature from the Lake Cane sensor at ${formatTime(it.takenAtMillis)}." }
                                ?: "Water temperature is estimated from recent air temperatures."
                            ) + (state.sensorProblem?.let { " Lake sensor: $it." } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    }
}

private fun ratingColor(r: SwimRating) = when (r) {
    SwimRating.GREAT -> Color(0xFF7BE07B)
    SwimRating.GOOD -> Lime
    SwimRating.CAUTION -> Color(0xFFFFB74D)
    SwimRating.NO_SWIM -> Color(0xFFFF6E6E)
}
