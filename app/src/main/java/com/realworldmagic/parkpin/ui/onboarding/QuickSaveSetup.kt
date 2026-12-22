package com.realworldmagic.parkpin.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.realworldmagic.parkpin.quicksave.QuickSavePrefs
import com.realworldmagic.parkpin.ui.settings.ChooseCarDialog
import com.realworldmagic.parkpin.ui.settings.canPinWidget
import com.realworldmagic.parkpin.ui.settings.hasNotifications
import com.realworldmagic.parkpin.ui.settings.requestAddTile
import com.realworldmagic.parkpin.ui.settings.requestPinWidget

/** Optional quick-save setup on the last intro page. Rows the phone can't do from here are left out. */
@Composable
internal fun QuickSaveSetup(showMessage: (String) -> Unit) {
    val context = LocalContext.current
    var carName by remember {
        mutableStateOf(QuickSavePrefs.carBtAddress(context)?.let { QuickSavePrefs.carName(context) ?: it })
    }
    var choosingCar by remember { mutableStateOf(false) }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (!ok) showMessage("Notifications are off, so ParkPin can't ask when your car disconnects.")
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        SetupRow(Icons.Filled.TouchApp, "Quick Settings tile", "One tap from any screen", "Add") {
            requestAddTile(context, showMessage)
        }
    }
    if (remember { canPinWidget(context) }) {
        SetupRow(Icons.Filled.Widgets, "Home-screen widget", "Save, or see how far the car is", "Add") {
            requestPinWidget(context, showMessage)
        }
    }
    SetupRow(
        Icons.Filled.Bluetooth,
        "Car Bluetooth",
        carName?.let { "On for $it" } ?: "Offers to save when your car disconnects",
        if (carName == null) "Choose" else "Change",
    ) { choosingCar = true }

    if (choosingCar) {
        ChooseCarDialog(
            onDismiss = { choosingCar = false },
            onChosen = {
                carName = it.name
                if (!hasNotifications(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            showMessage = showMessage,
        )
    }
}

@Composable
private fun SetupRow(icon: ImageVector, title: String, detail: String, action: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.medium)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalButton(
            onClick = onClick,
            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "$action: $title" },
        ) { Text(action) }
    }
}
