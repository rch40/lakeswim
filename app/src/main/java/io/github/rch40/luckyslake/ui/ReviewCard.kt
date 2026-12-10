package io.github.rch40.luckyslake.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.domain.SwimSource
import io.github.rch40.luckyslake.domain.localDate

/**
 * An imported swim that hasn't been logged yet. Deliberately looks different from a logged swim
 * (outlined, amber, "suggested") and says the crossing count is an estimate from distance.
 */
@Composable
fun ReviewCard(swim: Swim, onConfirm: () -> Unit, onEdit: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val amber = Color(0xFFFFB74D)
    OutlinedCard(
        modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, amber),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.background),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("SUGGESTED · NOT IN YOUR LOG YET", style = MaterialTheme.typography.labelMedium, color = amber)
            Text(formatDate(swim.localDate()), style = MaterialTheme.typography.titleLarge)
            val from = when (swim.source) {
                SwimSource.STRAVA -> "Strava"
                else -> "your watch (Health Connect)"
            }
            Text(
                "From $from: ${formatDistance(swim.distanceMeters)} in ${formatClock(swim.durationMillis / 1000)}. " +
                    "That's about ${swim.crossings} crossing${if (swim.crossings == 1) "" else "s"}.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                if (swim.locationConfirmed) "GPS shows this swim was at Lake Cane."
                else "No GPS was shared, so check this was a Lake Cane swim.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onConfirm) { Text("ADD ${swim.crossings} TO LOG") }
                TextButton(onClick = onEdit) { Text("EDIT") }
                TextButton(onClick = onDismiss) { Text("DISMISS") }
            }
        }
    }
}
