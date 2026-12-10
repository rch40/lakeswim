package io.github.rch40.luckyslake.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.rch40.luckyslake.domain.Badges
import io.github.rch40.luckyslake.domain.LAKE_ZONE
import io.github.rch40.luckyslake.domain.Profile
import io.github.rch40.luckyslake.domain.Stats
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.domain.localDate
import java.time.LocalDate

/** Mirrors the site's dashboard: badge, name, total crossings, logs, active for, latest log. */
@Composable
fun DashboardScreen(
    profile: Profile,
    swims: List<Swim>,
    toReview: List<Swim>,
    conditions: ConditionsState,
    onRefreshConditions: () -> Unit,
    onEdit: (Swim) -> Unit,
    onConfirm: (Swim) -> Unit,
    onDismiss: (Swim) -> Unit,
    modifier: Modifier = Modifier,
) {
    val total = Stats.totalCrossings(profile, swims)
    val badge = Badges.current(total)
    val next = Badges.next(total)
    var showBadges by remember { mutableStateOf(false) }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().clickable { showBadges = true }.padding(top = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("DASHBOARD", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(badge?.name?.uppercase() ?: "LOG YOUR FIRST CROSSING", style = MaterialTheme.typography.labelLarge)
            Text(profile.displayName.uppercase(), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
            // Ring shows progress from the current badge to the next one.
            val floor = badge?.minLaps ?: 0
            val progress = if (next == null) 1f else ((total - floor).toFloat() / (next.minLaps - floor)).coerceIn(0f, 1f)
            Box(Modifier.padding(vertical = 12.dp).size(220.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 14.dp,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    strokeCap = StrokeCap.Round,
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$total", fontSize = 64.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("CROSSINGS", style = MaterialTheme.typography.labelLarge)
                }
            }
            if (next != null) {
                Text(
                    "${next.minLaps - total} to ${next.name} · tap for all badges",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Stat("LOGS", swims.size.toString(), Modifier.weight(1f))
            Stat("ACTIVE FOR", Stats.activeFor(swims.minByOrNull { it.startMillis }?.localDate(), LocalDate.now(LAKE_ZONE)), Modifier.weight(1f))
        }
        if (toReview.isNotEmpty()) {
            Text("TO REVIEW (${toReview.size})", style = MaterialTheme.typography.titleLarge, color = Color(0xFFFFB74D))
            Text(
                "Swims found on your watch or Strava. They don't count until you add them.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            toReview.forEach { swim ->
                ReviewCard(swim, onConfirm = { onConfirm(swim) }, onEdit = { onEdit(swim) }, onDismiss = { onDismiss(swim) })
            }
        }
        ConditionsCard(conditions, onRefreshConditions)
        swims.firstOrNull()?.let { latest ->
            Text("LATEST LOG", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            SwimCard(latest, onEdit = { onEdit(latest) })
        }
    }

    if (showBadges) {
        AlertDialog(
            onDismissRequest = { showBadges = false },
            confirmButton = { TextButton(onClick = { showBadges = false }) { Text("CLOSE") } },
            title = { Text("LAPS OF HONOR") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Badges.all) { b ->
                        val earned = total >= b.minLaps
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (earned) Icons.Filled.EmojiEvents else Icons.Outlined.Lock,
                                contentDescription = if (earned) "Earned" else "Locked",
                                tint = if (earned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            )
                            Text(b.name, Modifier.weight(1f).padding(start = 12.dp), fontWeight = if (earned) FontWeight.Bold else FontWeight.Normal)
                            Text("${b.minLaps}+")
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge)
    }
}
