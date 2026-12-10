package io.github.rch40.luckyslake.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.SentimentNeutral
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.rch40.luckyslake.domain.Conditions
import io.github.rch40.luckyslake.domain.Crossings
import io.github.rch40.luckyslake.domain.Health
import io.github.rch40.luckyslake.domain.LAKE_ZONE
import io.github.rch40.luckyslake.domain.Stroke
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.domain.SwimSource
import io.github.rch40.luckyslake.domain.WaterQuality
import io.github.rch40.luckyslake.domain.Weather
import io.github.rch40.luckyslake.domain.fromCode
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.UUID

/**
 * The swim log form, with the same fields as luckysapp.com's "New swim log".
 * Used both for the Log tab ([existing] = null) and for editing a swim.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SwimForm(
    existing: Swim?,
    conditions: Conditions?,
    onSave: (Swim) -> Unit,
    modifier: Modifier = Modifier,
    onDelete: ((String) -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
) {
    val startZoned = existing?.let { Instant.ofEpochMilli(it.startMillis).atZone(LAKE_ZONE) }
    var date by remember { mutableStateOf(startZoned?.toLocalDate() ?: LocalDate.now(LAKE_ZONE)) }
    var crossings by remember { mutableStateOf(existing?.crossings?.toString() ?: "") }
    var stroke by remember { mutableStateOf(existing?.stroke) }
    val existingSeconds = existing?.durationMillis?.div(1000) ?: 0L
    var minutes by remember { mutableStateOf(if (existingSeconds > 0) (existingSeconds / 60).toString() else "") }
    var seconds by remember { mutableStateOf(if (existingSeconds > 0) (existingSeconds % 60).toString() else "") }
    var weather by remember { mutableStateOf(existing?.weather ?: if (existing == null) conditions?.let { Weather.fromCode(it.weatherCode) } else null) }
    var waterTemp by remember {
        mutableStateOf(
            existing?.waterTempF?.toString()
                ?: if (existing == null) conditions?.estimatedWaterTempF?.toInt()?.coerceIn(55, 99)?.toString() ?: "80" else "",
        )
    }
    var health by remember { mutableStateOf(existing?.health) }
    var waterQuality by remember { mutableStateOf(existing?.waterQuality) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    val crossingsValue = crossings.toIntOrNull()
    val totalSeconds = (minutes.toLongOrNull() ?: 0) * 60 + (seconds.toLongOrNull() ?: 0)
    val waterTempValue = waterTemp.toIntOrNull()
    val valid = crossingsValue != null && crossingsValue > 0 &&
        (seconds.toLongOrNull() ?: 0) < 60 && (waterTemp.isBlank() || waterTempValue in 40..110)

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(if (existing == null) "NEW SWIM LOG" else "EDIT SWIM LOG", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)

        Field("DATE") {
            OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) { Text(formatDate(date)) }
        }
        Field("CROSSINGS") {
            NumberField(crossings, { crossings = it }, "Crossings", Modifier.fillMaxWidth())
        }
        Field("STROKE") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stroke.entries.forEach { s ->
                    FilterChip(selected = stroke == s, onClick = { stroke = if (stroke == s) null else s }, label = { Text(s.label) })
                }
            }
        }
        Field("TIME") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(minutes, { minutes = it }, "minutes", Modifier.weight(1f))
                NumberField(seconds, { seconds = it }, "seconds", Modifier.weight(1f))
            }
        }
        Field("WEATHER") {
            IconChoice(
                options = Weather.entries,
                selected = weather,
                icon = { weatherIcon(it) },
                label = { it.label },
                onSelect = { weather = it },
            )
        }
        Field("WATER TEMP (°F)") {
            NumberField(waterTemp, { waterTemp = it }, "°F", Modifier.fillMaxWidth())
        }
        Field("HEALTH") {
            IconChoice(
                options = Health.entries,
                selected = health,
                icon = { healthIcon(it) },
                label = { it.label },
                onSelect = { health = it },
            )
        }
        Field("WATER QUALITY") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WaterQuality.entries.forEach { q ->
                    FilterChip(selected = waterQuality == q, onClick = { waterQuality = if (waterQuality == q) null else q }, label = { Text(q.label) })
                }
            }
        }
        Field("NOTES") {
            OutlinedTextField(value = notes, onValueChange = { notes = it }, modifier = Modifier.fillMaxWidth(), minLines = 2)
        }

        if (existing != null && existing.diagnostics.isNotBlank()) {
            Field("IMPORT DETAILS") {
                SelectionContainer {
                    Text(existing.diagnostics, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                }
            }
        }

        Button(
            enabled = valid,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val timeOfDay = startZoned?.toLocalTime() ?: LocalTime.of(7, 0)
                val start = date.atTime(timeOfDay).atZone(LAKE_ZONE)
                val base = existing ?: Swim(
                    id = UUID.randomUUID().toString(),
                    source = SwimSource.MANUAL,
                    startMillis = 0, endMillis = 0, distanceMeters = 0.0,
                    weatherSummary = conditions?.summary.orEmpty(),
                )
                val isImport = base.source != SwimSource.MANUAL
                onSave(
                    base.copy(
                        startMillis = start.toInstant().toEpochMilli(),
                        endMillis = start.plusSeconds(totalSeconds).toInstant().toEpochMilli(),
                        // Manual swims are logged in crossings; imports keep their measured distance.
                        distanceMeters = if (isImport) base.distanceMeters else crossingsValue!! * Crossings.CROSSING_METERS,
                        crossingsOverride = crossingsValue?.takeIf { isImport && it != Crossings.fromDistance(base.distanceMeters) },
                        stroke = stroke,
                        weather = weather,
                        waterTempF = waterTempValue,
                        health = health,
                        waterQuality = waterQuality,
                        notes = notes.trim(),
                        edited = isImport,
                        // Saving is the swimmer confirming the swim, and that it was at Lake Cane.
                        locationConfirmed = true,
                        confirmed = true,
                    ),
                )
            },
        ) { Text("SAVE") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onCancel != null) TextButton(onClick = onCancel) { Text("CANCEL") }
            if (existing != null && onDelete != null) TextButton(onClick = { onDelete(existing.id) }) { Text("DELETE") }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    showDatePicker = false
                }) { Text("OK") }
            },
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun Field(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit).take(4)) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

/** A row of tappable icons where tapping the selected one clears it. */
@Composable
private fun <T> IconChoice(
    options: List<T>,
    selected: T?,
    icon: (T) -> ImageVector,
    label: (T) -> String,
    onSelect: (T?) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        options.forEach { option ->
            val on = option == selected
            IconToggleButton(checked = on, onCheckedChange = { onSelect(if (on) null else option) }) {
                Icon(
                    icon(option),
                    contentDescription = label(option),
                    tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        selected?.let { Text(label(it), color = MaterialTheme.colorScheme.primary) }
    }
}

fun weatherIcon(w: Weather): ImageVector = when (w) {
    Weather.SUNNY -> Icons.Filled.WbSunny
    Weather.PARTLY_CLOUDY -> Icons.Filled.Cloud
    Weather.RAIN -> Icons.Filled.Umbrella
    Weather.STORM -> Icons.Filled.Thunderstorm
}

fun healthIcon(h: Health): ImageVector = when (h) {
    Health.GOOD -> Icons.Filled.SentimentSatisfied
    Health.OK -> Icons.Filled.SentimentNeutral
    Health.BAD -> Icons.Filled.SentimentDissatisfied
}
