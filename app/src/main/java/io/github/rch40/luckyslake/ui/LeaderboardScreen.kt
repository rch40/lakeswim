package io.github.rch40.luckyslake.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.rch40.luckyslake.domain.LAKE_ZONE
import io.github.rch40.luckyslake.domain.Leaderboard
import io.github.rch40.luckyslake.domain.LeaderboardMetric
import io.github.rch40.luckyslake.domain.LeaderboardRow
import io.github.rch40.luckyslake.domain.LeaderboardScope
import io.github.rch40.luckyslake.domain.Profile
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.domain.SwimmerSwims
import java.time.LocalDate
import java.util.Locale

/** Overall or Daily, by Crossings or Time, like the site's leaderboard. */
@Composable
fun LeaderboardScreen(profile: Profile, mySwims: List<Swim>, others: List<SwimmerSwims>, modifier: Modifier = Modifier) {
    var scope by rememberSaveable { mutableStateOf(LeaderboardScope.OVERALL) }
    var metric by rememberSaveable { mutableStateOf(LeaderboardMetric.CROSSINGS) }
    val swimmers = remember(profile, mySwims, others) {
        // Opting out hides you from the board, as on the site.
        if (profile.leaderboardOptIn) others + SwimmerSwims(profile.displayName, true, mySwims, profile.previousCrossings) else others
    }
    val today = LocalDate.now(LAKE_ZONE)

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Text("LEADERBOARD", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Toggle(LeaderboardScope.entries, scope, { it.label }) { scope = it }
            Toggle(LeaderboardMetric.entries, metric, { it.label }) { metric = it }
            Text(
                "Other swimmers are sample data until the app connects to the Lucky's leaderboard.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
        when (scope) {
            LeaderboardScope.OVERALL -> {
                item { Header(if (metric == LeaderboardMetric.CROSSINGS) "OVERALL NUMBER OF CROSSINGS" else "OVERALL TIME IN THE WATER") }
                rows(Leaderboard.overall(swimmers, metric), metric)
            }
            LeaderboardScope.DAILY -> Leaderboard.daily(swimmers, metric, today).forEach { day ->
                item(key = day.date.toString()) { Header(formatDayHeader(day.date)) }
                if (day.rows.isEmpty()) item(key = "${day.date}-none") { Text("NO DATA", Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                rows(day.rows, metric, keyPrefix = day.date.toString())
            }
        }
    }
}

private fun LazyListScope.rows(rows: List<LeaderboardRow>, metric: LeaderboardMetric, keyPrefix: String = "overall") {
    items(rows, key = { "$keyPrefix-${it.name}" }) { row ->
        val color = if (row.isYou) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        val weight = if (row.isYou) FontWeight.Bold else FontWeight.Normal
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${row.rank}", Modifier.width(40.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(row.name.uppercase(Locale.US), Modifier.weight(1f), color = color, fontWeight = weight)
            Text(
                if (metric == LeaderboardMetric.CROSSINGS) String.format(Locale.US, "%,d", row.value) else formatHours(row.value),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }
        HorizontalDivider()
    }
}

@Composable
private fun Header(text: String) =
    Text(text, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))

@Composable
private fun <T> Toggle(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        options.forEachIndexed { i, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(i, options.size),
            ) { Text(label(option).uppercase(Locale.US)) }
        }
    }
}
