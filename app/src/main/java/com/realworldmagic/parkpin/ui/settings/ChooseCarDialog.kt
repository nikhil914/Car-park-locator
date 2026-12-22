package com.realworldmagic.parkpin.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.realworldmagic.parkpin.quicksave.CarAssociation
import com.realworldmagic.parkpin.quicksave.CarCandidate

internal const val BLUETOOTH_NEEDED = "Nearby devices permission is needed to detect your car disconnecting."

/**
 * Picks the car from the phone's paired Bluetooth devices, asking for the Nearby devices permission
 * first when needed. Used by Settings and the intro. [onDismiss] is always called at the end.
 */
@Composable
internal fun ChooseCarDialog(
    onDismiss: () -> Unit,
    onChosen: (CarCandidate) -> Unit,
    showMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var candidates by remember { mutableStateOf<List<CarCandidate>?>(null) }

    fun loadDevices() {
        val devices = CarAssociation.bondedDevices(context)
        if (devices.isEmpty()) {
            showMessage("No paired Bluetooth devices found. Pair your car in Android Bluetooth settings first.")
            onDismiss()
        } else {
            candidates = devices
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) {
            loadDevices()
        } else {
            showMessage(BLUETOOTH_NEEDED)
            onDismiss()
        }
    }
    LaunchedEffect(Unit) {
        if (!hasBluetoothConnect(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permission.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            loadDevices()
        }
    }

    candidates?.let { list ->
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = { Icon(Icons.Filled.DirectionsCar, null) },
            title = { Text("Choose your car") },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(list, key = { it.address }) { candidate ->
                        ListItem(
                            modifier = Modifier.padding(vertical = 2.dp),
                            headlineContent = { Text(candidate.name) },
                            supportingContent = { Text(candidate.address) },
                            trailingContent = {
                                TextButton(onClick = {
                                    CarAssociation.chooseCar(context, candidate)
                                    onChosen(candidate)
                                    showMessage("Auto-save on for ${candidate.name}")
                                    onDismiss()
                                }) { Text("Use") }
                            },
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        )
    }
}
