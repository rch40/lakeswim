package io.github.rch40.luckyslake.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.rch40.luckyslake.domain.Profile

/** The site's Settings page, plus the app's data connections. */
@Composable
fun SettingsScreen(
    profile: Profile,
    stravaConnected: Boolean,
    stravaName: String?,
    syncing: Boolean,
    onSave: (Profile) -> Unit,
    onHealthConnect: () -> Unit,
    onStrava: () -> Unit,
    onDisconnectStrava: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var first by remember(profile) { mutableStateOf(profile.firstName) }
    var last by remember(profile) { mutableStateOf(profile.lastName) }
    var previous by remember(profile) { mutableStateOf(if (profile.previousCrossings > 0) profile.previousCrossings.toString() else "") }
    var optIn by remember(profile) { mutableStateOf(profile.leaderboardOptIn) }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("SETTINGS", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(first, { first = it }, label = { Text("First name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(last, { last = it }, label = { Text("Last name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            previous, { previous = it.filter(Char::isDigit).take(5) },
            label = { Text("Previous crossings") },
            supportingText = { Text("Crossings you swam before using the app. They count toward your total and badges.") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Show me on the leaderboard", Modifier.weight(1f))
            Switch(checked = optIn, onCheckedChange = { optIn = it })
        }
        Button(
            onClick = { onSave(Profile(first.trim(), last.trim(), previous.toIntOrNull() ?: 0, optIn)) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("SAVE") }

        Text("CONNECTIONS", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("HEALTH CONNECT", style = MaterialTheme.typography.labelLarge)
                Text(
                    "Imports open water swims from Garmin, Samsung, Fitbit and other apps that sync to Health Connect.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(onClick = onHealthConnect) { Text("IMPORT NOW") }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("STRAVA", style = MaterialTheme.typography.labelLarge)
                Text(
                    if (stravaConnected) "Connected" + (stravaName?.let { " as $it" } ?: "") + ". Swims sync each time the app opens."
                    else "Imports swims with GPS, so the app knows they were at Lake Cane.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onStrava, enabled = !syncing) { Text(if (stravaConnected) "SYNC NOW" else "CONNECT STRAVA") }
                    if (stravaConnected) TextButton(onClick = onDisconnectStrava) { Text("DISCONNECT") }
                }
            }
        }
    }
}
