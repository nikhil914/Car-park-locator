package com.realworldmagic.parkpin.ui.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.realworldmagic.parkpin.data.ThemeMode
import com.realworldmagic.parkpin.ui.components.rememberUnusedAppRestrictions
import com.realworldmagic.parkpin.ui.util.ExportFormat
import com.realworldmagic.parkpin.ui.util.appVersionName
import com.realworldmagic.parkpin.ui.util.shareHistoryExport
import kotlinx.coroutines.launch

private val LeadOptions = listOf(5, 10, 15, 30)

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        title.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp).semantics { heading() },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)) {
    val s by vm.settings.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val version = remember { appVersionName(context) }

    fun export(format: ExportFormat) {
        vm.loadHistoryForExport { spots ->
            if (spots.isEmpty()) scope.launch { snackbar.showSnackbar("Nothing to export yet") }
            else shareHistoryExport(context, spots, format)
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Settings") }) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            SettingsSectionHeader("Appearance")
            ListItem(
                leadingContent = { Icon(Icons.Filled.DarkMode, null) },
                headlineContent = { Text("Theme") },
                supportingContent = {
                    val modes = ThemeMode.entries
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        modes.forEachIndexed { i, mode ->
                            SegmentedButton(
                                selected = s.themeMode == mode,
                                onClick = { vm.setThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index = i, count = modes.size),
                            ) {
                                Text(
                                    when (mode) {
                                        ThemeMode.SYSTEM -> "System"
                                        ThemeMode.LIGHT -> "Light"
                                        ThemeMode.DARK -> "Dark"
                                    }
                                )
                            }
                        }
                    }
                },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ListItem(
                    leadingContent = { Icon(Icons.Filled.Palette, null) },
                    headlineContent = { Text("Wallpaper colors") },
                    supportingContent = { Text("Use your phone's Material You colors instead of ParkPin's") },
                    trailingContent = { Switch(checked = s.dynamicColor, onCheckedChange = vm::setDynamicColor) },
                )
            }

            SettingsSectionHeader("Guidance")
            ListItem(
                leadingContent = { Icon(Icons.Filled.Straighten, null) },
                headlineContent = { Text("Metric units") },
                supportingContent = { Text(if (s.useMetric) "Meters / kilometers" else "Feet / miles") },
                trailingContent = { Switch(checked = s.useMetric, onCheckedChange = vm::setUseMetric) },
            )
            ListItem(
                leadingContent = { Icon(Icons.Filled.ViewInAr, null) },
                headlineContent = { Text("AR guide") },
                supportingContent = { Text("Show the camera-based AR view") },
                trailingContent = { Switch(checked = s.arEnabled, onCheckedChange = vm::setArEnabled) },
            )
            ListItem(
                leadingContent = { Icon(Icons.Filled.WbSunny, null) },
                headlineContent = { Text("Keep screen on while guiding") },
                trailingContent = { Switch(checked = s.keepScreenOn, onCheckedChange = vm::setKeepScreenOn) },
            )

            SettingsSectionHeader("Reminders")
            ListItem(
                leadingContent = { Icon(Icons.Filled.Notifications, null) },
                headlineContent = { Text("Meter reminder") },
                supportingContent = {
                    Column {
                        Text("Notify ${s.meterReminderLeadMinutes} min before the meter expires")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LeadOptions.forEach { m ->
                                FilterChip(
                                    selected = s.meterReminderLeadMinutes == m,
                                    onClick = { vm.setLeadMinutes(m) },
                                    label = { Text("$m min") },
                                )
                            }
                        }
                    }
                },
            )

            QuickSaveSettingsSection(showMessage = { msg -> scope.launch { snackbar.showSnackbar(msg) } })

            val unusedApp = rememberUnusedAppRestrictions()
            if (unusedApp.active) {
                ListItem(
                    leadingContent = { Icon(Icons.Filled.Bedtime, null) },
                    headlineContent = { Text("Keep ParkPin ready") },
                    supportingContent = {
                        Text(
                            "If you don't use ParkPin for a few months, Android can take away its permissions and, on " +
                                "newer phones, stop meter reminders. To prevent that, turn off \"${unusedApp.switchName}\".",
                        )
                    },
                    trailingContent = { TextButton(onClick = unusedApp.openSettings) { Text("Open") } },
                )
            }

            SettingsSectionHeader("Your data")
            ListItem(
                leadingContent = { Icon(Icons.Filled.FileDownload, null) },
                headlineContent = { Text("Export history") },
                supportingContent = {
                    Column {
                        Text("Share your saved spots as a spreadsheet (CSV) or map waypoints (GPX)")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                            OutlinedButton(onClick = { export(ExportFormat.CSV) }) { Text("CSV") }
                            OutlinedButton(onClick = { export(ExportFormat.GPX) }) { Text("GPX") }
                        }
                    }
                },
            )
            ListItem(
                leadingContent = { Icon(Icons.Filled.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
                headlineContent = { Text("Delete all history") },
                supportingContent = { Text("Removes every saved spot, including the active one") },
                trailingContent = {
                    Button(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    ) { Text("Delete") }
                },
            )
            val uriHandler = LocalUriHandler.current
            ListItem(
                leadingContent = { Icon(Icons.Filled.Lock, null) },
                headlineContent = { Text("Privacy") },
                supportingContent = {
                    Text(
                        "Your spots, notes and photos stay on this phone. No accounts, ads or analytics. " +
                            "The map loads tiles from OpenFreeMap, which sees your IP address and the area you view.",
                    )
                },
            )
            ListItem(
                leadingContent = { Icon(Icons.Filled.Policy, null) },
                headlineContent = { Text("Privacy policy") },
                supportingContent = { Text("Opens in your browser") },
                trailingContent = {
                    TextButton(onClick = { runCatching { uriHandler.openUri(PRIVACY_POLICY_URL) } }) { Text("Open") }
                },
            )

            SettingsSectionHeader("About")
            ListItem(
                leadingContent = { Icon(Icons.Filled.PlayCircle, null) },
                headlineContent = { Text("Show the intro again") },
                trailingContent = { TextButton(onClick = vm::replayIntro) { Text("Show") } },
            )
            ListItem(
                leadingContent = { Icon(Icons.Filled.Map, null) },
                headlineContent = { Text("Map data") },
                supportingContent = {
                    Text("Map tiles by OpenFreeMap © OpenMapTiles, data © OpenStreetMap contributors, available under the Open Database License (openstreetmap.org/copyright). Tiles viewed online are cached for offline use.")
                },
            )
            ListItem(
                leadingContent = { Icon(Icons.Filled.Info, null) },
                headlineContent = { Text("About ParkPin") },
                supportingContent = {
                    Text("Version $version. Where Did I Park? An offline car locator. Part of the Real-World Magic AR Toolbox.")
                },
            )
            HorizontalDivider(Modifier.padding(top = 8.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete all history?") },
            text = { Text("All saved parking spots, notes and meter reminders will be removed. This can't be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        vm.deleteAllHistory { n -> scope.launch { snackbar.showSnackbar("Deleted $n spot(s)") } }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete all") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

/** Public privacy policy (also linked from the Play listing). Change here when it moves to its own site. */
const val PRIVACY_POLICY_URL = "https://nikhil914.github.io/parkpin/privacy/"
