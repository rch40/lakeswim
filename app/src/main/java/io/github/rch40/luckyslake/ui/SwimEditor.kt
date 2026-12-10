package io.github.rch40.luckyslake.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.rch40.luckyslake.domain.Crossings
import io.github.rch40.luckyslake.domain.LAKE_ZONE
import io.github.rch40.luckyslake.domain.Stroke
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.domain.SwimSource
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

/**
 * Add or edit a swim. Pass null to log a new manual swim.
 * Editing an imported swim marks it as edited, and lets the swimmer fix the crossing count.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwimEditor(
    existing: Swim?,
    defaultWeather: String,
    onSave: (Swim) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val startZoned = existing?.let { Instant.ofEpochMilli(it.startMillis).atZone(LAKE_ZONE) }
    var date by remember { mutableStateOf(startZoned?.toLocalDate() ?: LocalDate.now(LAKE_ZONE)) }
    var time by remember { mutableStateOf(startZoned?.toLocalTime()?.format(TIME) ?: "07:00") }
    var minutes by remember {
        mutableStateOf(existing?.takeIf { it.durationMillis > 0 }?.let { (it.durationMillis / 60_000).toString() } ?: "")
    }
    var stroke by remember { mutableStateOf(existing?.stroke ?: Stroke.FREESTYLE) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var weather by remember { mutableStateOf(existing?.weatherSummary ?: defaultWeather) }
    var crossingsText by remember { mutableStateOf(existing?.crossings?.toString() ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    var strokeMenu by remember { mutableStateOf(false) }

    val crossingsValue = crossingsText.toIntOrNull()
    val minutesValue = minutes.toLongOrNull() ?: 0L // Duration is optional.
    val timeValue = runCatching { LocalTime.parse(time, TIME) }.getOrNull()
    val valid = crossingsValue != null && crossingsValue > 0 && timeValue != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Log a swim" else "Edit swim") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                        Text(date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)))
                    }
                    OutlinedTextField(
                        value = time, onValueChange = { time = it }, label = { Text("Start (24h)") },
                        singleLine = true, isError = timeValue == null, modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = crossingsText, onValueChange = { crossingsText = it.filter(Char::isDigit) },
                        label = { Text("Crossings") }, singleLine = true, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    OutlinedTextField(
                        value = minutes, onValueChange = { minutes = it.filter(Char::isDigit) },
                        label = { Text("Minutes (optional)") }, singleLine = true, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                ExposedDropdownMenuBox(expanded = strokeMenu, onExpandedChange = { strokeMenu = it }) {
                    OutlinedTextField(
                        value = stroke.label, onValueChange = {}, readOnly = true, label = { Text("Stroke") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(strokeMenu) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    )
                    DropdownMenu(expanded = strokeMenu, onDismissRequest = { strokeMenu = false }) {
                        Stroke.entries.forEach { s ->
                            DropdownMenuItem(text = { Text(s.label) }, onClick = { stroke = s; strokeMenu = false })
                        }
                    }
                }
                OutlinedTextField(value = weather, onValueChange = { weather = it }, label = { Text("Weather") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                if (existing != null && existing.diagnostics.isNotBlank()) {
                    Text("Import details", style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
                    androidx.compose.foundation.text.selection.SelectionContainer {
                        Text(
                            existing.diagnostics,
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        )
                    }
                }
                if (existing != null) {
                    TextButton(onClick = { onDelete(existing.id) }) { Text("Delete swim") }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                val start = date.atTime(timeValue!!).atZone(LAKE_ZONE)
                val swim = (existing ?: Swim(
                    id = UUID.randomUUID().toString(),
                    source = SwimSource.MANUAL,
                    startMillis = 0, endMillis = 0, distanceMeters = 0.0,
                )).copy(
                    startMillis = start.toInstant().toEpochMilli(),
                    endMillis = start.plusMinutes(minutesValue).toInstant().toEpochMilli(),
                    // Manual swims are logged in crossings; imported swims keep their measured distance.
                    distanceMeters = if (existing == null || existing.source == SwimSource.MANUAL) {
                        crossingsValue!! * Crossings.CROSSING_METERS
                    } else existing.distanceMeters,
                    stroke = stroke,
                    notes = notes.trim(),
                    weatherSummary = weather.trim(),
                    crossingsOverride = crossingsValue?.takeIf {
                        existing != null && existing.source != SwimSource.MANUAL &&
                            it != Crossings.fromDistance(existing.distanceMeters)
                    },
                    edited = existing != null && existing.source != SwimSource.MANUAL,
                    // Saving an edit is the swimmer confirming it was at Lake Cane.
                    locationConfirmed = true,
                )
                onSave(swim)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
        ) { DatePicker(state = state) }
    }
}

private val TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
