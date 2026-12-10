package io.github.rch40.luckyslake.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.domain.SwimmerSwims

/** "My logs" and "All logs", like the site's Swim History page. */
@Composable
fun HistoryScreen(
    mySwims: List<Swim>,
    toReview: List<Swim>,
    others: List<SwimmerSwims>,
    myName: String,
    onEdit: (Swim) -> Unit,
    onConfirm: (Swim) -> Unit,
    onDismiss: (Swim) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // All logs: everyone's swims from the last 30 days, newest first.
    val allLogs = remember(mySwims, others) {
        val cutoff = System.currentTimeMillis() - 30L * 86_400_000
        (others.flatMap { s -> s.swims.map { it to s.name } } + mySwims.map { it to myName })
            .filter { it.first.startMillis >= cutoff }
            .sortedByDescending { it.first.startMillis }
    }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("SWIM HISTORY", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                listOf("MY LOGS", "ALL LOGS").forEachIndexed { i, label ->
                    SegmentedButton(selected = tab == i, onClick = { tab = i }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(label) }
                }
            }
        }
        if (tab == 0) {
            items(toReview, key = { "review-${it.id}" }) { swim ->
                ReviewCard(swim, onConfirm = { onConfirm(swim) }, onEdit = { onEdit(swim) }, onDismiss = { onDismiss(swim) })
            }
            if (mySwims.isEmpty()) item { Text("No swims yet. Tap + to log one, or connect Health Connect or Strava in Settings.") }
            items(mySwims, key = { it.id }) { swim -> SwimCard(swim, onEdit = { onEdit(swim) }) }
        } else {
            item {
                Text(
                    "Other swimmers are sample data until the app connects to the Lucky's leaderboard.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(allLogs, key = { "${it.second}-${it.first.id}" }) { (swim, name) ->
                SwimCard(swim, swimmerName = name, onEdit = if (name == myName && mySwims.any { it.id == swim.id }) ({ onEdit(swim) }) else null)
            }
        }
    }
}
