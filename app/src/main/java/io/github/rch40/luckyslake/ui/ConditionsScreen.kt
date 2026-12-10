package io.github.rch40.luckyslake.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.rch40.luckyslake.domain.Conditions
import io.github.rch40.luckyslake.domain.SwimRating
import java.util.Locale

@Composable
fun ConditionsScreen(state: ConditionsState, onRefresh: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Lake Cane right now", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        when (state) {
            ConditionsState.Loading -> CircularProgressIndicator()
            is ConditionsState.Failed -> Text("Couldn't load conditions: ${state.message}")
            is ConditionsState.Loaded -> ConditionsDetail(state.conditions)
        }
        OutlinedButton(onClick = onRefresh) { Text("Refresh") }
        Text(
            "Weather from Open-Meteo. Water temperature is an estimate from the past week's air temperatures, " +
                "not a measurement.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun ConditionsDetail(c: Conditions) {
    val rating = c.rating
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ratingColor(rating)),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(rating.label, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
            Text(rating.detail, color = Color.White)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Stat("Air", "${c.airTempF.toInt()}°F", Modifier.weight(1f))
        Stat("Water (est.)", "${c.estimatedWaterTempF.toInt()}°F", Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Stat("Wind", "${c.windMph.toInt()} mph", Modifier.weight(1f))
        Stat("UV index", String.format(Locale.US, "%.0f", c.uvIndex), Modifier.weight(1f))
    }
    Text("Sky: ${c.description}", style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}

private fun ratingColor(r: SwimRating) = when (r) {
    SwimRating.GREAT -> Color(0xFF1B7F3B)
    SwimRating.GOOD -> Color(0xFF0B5C8A)
    SwimRating.CAUTION -> Color(0xFFB26A00)
    SwimRating.NO_SWIM -> Color(0xFFB3261E)
}
