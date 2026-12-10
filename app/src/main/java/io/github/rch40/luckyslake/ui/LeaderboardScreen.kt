package io.github.rch40.luckyslake.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.rch40.luckyslake.domain.LAKE_ZONE
import io.github.rch40.luckyslake.domain.Leaderboard
import io.github.rch40.luckyslake.domain.LeaderboardPeriod
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.domain.SwimmerSwims
import java.time.LocalDate

@Composable
fun LeaderboardScreen(mySwims: List<Swim>, others: List<SwimmerSwims>, modifier: Modifier = Modifier) {
    var period by rememberSaveable { mutableStateOf(LeaderboardPeriod.MONTH) }
    val rows = Leaderboard.rows(
        others + SwimmerSwims("You", isYou = true, swims = mySwims),
        period,
        LocalDate.now(LAKE_ZONE),
    )
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LeaderboardPeriod.entries.forEach { p ->
                    FilterChip(selected = p == period, onClick = { period = p }, label = { Text(p.label) })
                }
            }
            Text(
                "Other swimmers are sample data until the app connects to the shared Lucky's leaderboard.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        items(rows, key = { it.name }) { row ->
            val weight = if (row.isYou) FontWeight.Bold else FontWeight.Normal
            val color = if (row.isYou) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${row.rank}", Modifier.width(36.dp), fontWeight = weight, color = color)
                Text(row.name, Modifier.weight(1f), fontWeight = weight, color = color)
                Text("${row.crossings} ✕", fontWeight = FontWeight.Bold, color = color)
            }
            HorizontalDivider()
        }
    }
}
