package io.github.rch40.luckyslake.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.rch40.luckyslake.domain.Badges

@Composable
fun BadgesScreen(totalCrossings: Int, modifier: Modifier = Modifier) {
    val current = Badges.current(totalCrossings)
    val next = Badges.next(totalCrossings)
    LazyColumn(
        modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text("Laps of Honor", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("$totalCrossings crossings so far · ${current?.name ?: "No badge yet"}")
            if (next != null) {
                val floor = current?.minLaps ?: 0
                val progress = (totalCrossings - floor).toFloat() / (next.minLaps - floor)
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                )
                Text("${next.minLaps - totalCrossings} more to ${next.name}", style = MaterialTheme.typography.bodySmall)
            }
        }
        items(Badges.all) { badge ->
            val earned = totalCrossings >= badge.minLaps
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (earned) Icons.Filled.EmojiEvents else Icons.Outlined.Lock,
                        contentDescription = if (earned) "Earned" else "Locked",
                        tint = if (earned) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                    )
                    Text(badge.name, Modifier.weight(1f).padding(start = 12.dp), fontWeight = if (earned) FontWeight.Bold else FontWeight.Normal)
                    Text("${badge.minLaps}+")
                }
            }
        }
    }
}
