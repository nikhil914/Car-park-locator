package com.realworldmagic.parkpin.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.realworldmagic.parkpin.domain.ParkingSpot
import com.realworldmagic.parkpin.domain.ParkingTimes

/** Meter choice in the sheet: null = leave as is, 0 = no meter, else minutes from now. */
private fun meterLabel(min: Int): String = when {
    min == 0 -> "No meter"
    min % 60 == 0 -> "${min / 60} h"
    else -> "$min min"
}

/**
 * "Add details" sheet shown right after saving: floor chips, meter presets and a note.
 * Two taps for the common garage case; fully skippable.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickDetailsSheet(
    spot: ParkingSpot,
    onDismiss: () -> Unit,
    onSave: (floor: String, note: String, meterMinutes: Int?) -> Unit,
    onMore: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var floor by rememberSaveable(spot.id) { mutableStateOf(spot.floorLabel.orEmpty()) }
    var note by rememberSaveable(spot.id) { mutableStateOf(spot.note) }
    var meter by rememberSaveable(spot.id) { mutableStateOf<Int?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Text("Spot saved. Add details?", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Text(
                "Optional. It helps you find the car in a big garage.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))
            Text("Floor", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ParkingTimes.FLOOR_PRESETS.forEach { f ->
                    FilterChip(
                        selected = floor.equals(f, ignoreCase = true),
                        onClick = { floor = if (floor.equals(f, ignoreCase = true)) "" else f },
                        label = { Text(f) },
                    )
                }
            }
            OutlinedTextField(
                value = floor,
                onValueChange = { floor = it.take(12) },
                label = { Text("Other floor or zone (e.g. P3, Blue)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(16.dp))
            Text("Parking meter", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf(0) + ParkingTimes.METER_PRESETS_MIN).forEach { m ->
                    FilterChip(
                        selected = meter == m,
                        onClick = { meter = if (meter == m) null else m },
                        label = { Text(meterLabel(m)) },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("Note (e.g. row C, near the lift)") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
            )

            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onMore) {
                    Icon(Icons.Filled.PhotoCamera, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Photo & more")
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Skip") }
                Button(onClick = { onSave(floor, note, meter) }) { Text("Save") }
            }
        }
    }
}
