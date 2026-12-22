package com.realworldmagic.parkpin.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import com.realworldmagic.parkpin.domain.HistoryStats
import com.realworldmagic.parkpin.domain.HistoryTools
import com.realworldmagic.parkpin.ui.util.shareSpot
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.realworldmagic.parkpin.domain.SpokenText
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.clickable
import com.realworldmagic.parkpin.domain.GeoMath
import com.realworldmagic.parkpin.domain.ParkingSpot
import com.realworldmagic.parkpin.ui.components.LocationPermissions
import com.realworldmagic.parkpin.ui.components.hasAnyPermission
import com.realworldmagic.parkpin.ui.util.formatDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(onGuide: (Long) -> Unit) {
    val context = LocalContext.current
    val locationAllowed = remember { hasAnyPermission(context, LocationPermissions) }
    val vm: HistoryViewModel = viewModel(factory = HistoryViewModel.factory(locationAllowed))
    val ui by vm.state.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<ParkingSpot?>(null) }

    var query by rememberSaveable { mutableStateOf("") }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(ui.message) {
        ui.message?.let {
            snackbar.showSnackbar(it)
            vm.messageShown()
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("History", modifier = Modifier.semantics { heading() }) }) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (ui.loaded && ui.spots.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Filled.History, null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(12.dp))
                Text(
                    "No parking history yet",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    "Spots you save appear here so you can find your way back again.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val filtered = ui.spots.filter { HistoryTools.matches(it, query, formatDateTime(it.savedAtMs)) }
            val sections = HistoryTools.group(filtered, System.currentTimeMillis())
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                item(key = "stats") { StatsStrip(ui.stats) }
                item(key = "search") {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search notes, floors, dates") },
                        leadingIcon = { Icon(Icons.Filled.Search, null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Clear, "Clear search") }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                if (filtered.isEmpty()) {
                    item(key = "nomatch") {
                        Text(
                            "No spots match \"$query\"",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                        )
                    }
                }
                sections.forEach { section ->
                    item(key = "h_" + section.title) {
                        Text(
                            section.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 24.dp, top = 12.dp, bottom = 4.dp).semantics { heading() },
                        )
                    }
                    items(section.spots, key = { it.id }) { spot ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value != SwipeToDismissBoxValue.Settled) pendingDelete = spot
                                false // wait for confirmation dialog
                            },
                        )
                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {
                                Box(
                                    Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp)
                                        .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(16.dp))
                                        .padding(horizontal = 20.dp),
                                    contentAlignment = Alignment.CenterEnd,
                                ) { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.onErrorContainer) }
                            },
                        ) {
                            HistoryRow(
                                spot = spot,
                                distance = ui.fix?.takeIf { spot.hasLocation }?.let { GeoMath.distanceMeters(it.point, spot.point) },
                                metric = ui.settings.useMetric,
                                onClick = { onGuide(spot.id) },
                                onDelete = { pendingDelete = spot },
                                onRepark = { vm.repark(spot) },
                                onShare = { shareSpot(context, spot) },
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { spot ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete this spot?") },
            text = { Text("Saved ${formatDateTime(spot.savedAtMs)}. This can't be undone.") },
            confirmButton = {
                Button(onClick = { vm.delete(spot); pendingDelete = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun HistoryRow(
    spot: ParkingSpot,
    distance: Double?,
    metric: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onRepark: () -> Unit,
    onShare: () -> Unit,
) {
    val savedAt = formatDateTime(spot.savedAtMs)
    var menuOpen by remember { mutableStateOf(false) }
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(16.dp))
            .heightIn(min = 56.dp)
            .clickable(onClickLabel = "guide to this spot", role = Role.Button, onClick = onClick)
            .semantics {
                if (spot.isActive) stateDescription = "Active spot"
                // Swipe-to-delete is not reachable with TalkBack: expose it as an action too.
                customActions = listOf(
                    CustomAccessibilityAction("Delete spot") { onDelete(); true },
                    CustomAccessibilityAction("Parked here again") { onRepark(); true },
                    CustomAccessibilityAction("Share spot") { onShare(); true },
                )
            },
        overlineContent = if (spot.isActive) {
            {
                Text(
                    "ACTIVE",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.clearAndSetSemantics { },
                )
            }
        } else null,
        leadingContent = {
            Icon(
                if (spot.isActive) Icons.Filled.DirectionsCar else Icons.Filled.Navigation,
                null,
                tint = if (spot.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        headlineContent = { Text("Parked $savedAt") },
        supportingContent = {
            val parts = listOfNotNull(
                spot.note.takeIf { it.isNotBlank() },
                spot.floorLabel?.takeIf { it.isNotBlank() }?.let { "Floor $it" },
                spot.address,
            )
            if (parts.isNotEmpty()) Text(parts.joinToString(" · "), maxLines = 3, overflow = TextOverflow.Ellipsis)
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                distance?.let {
                    Text(
                        GeoMath.formatDistance(it, metric),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        modifier = Modifier.semantics { contentDescription = SpokenText.distance(it, metric) + " away" },
                    )
                }
                Spacer(Modifier.width(4.dp))
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Delete spot from $savedAt") }
                Box {
                    IconButton(onClick = { menuOpen = true }) { Icon(Icons.Filled.MoreVert, "More actions for spot from $savedAt") }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        if (!spot.isActive) {
                            DropdownMenuItem(
                                text = { Text("Parked here again") },
                                leadingIcon = { Icon(Icons.Filled.Replay, null) },
                                onClick = { menuOpen = false; onRepark() },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Share") },
                            leadingIcon = { Icon(Icons.Filled.Share, null) },
                            onClick = { menuOpen = false; onShare() },
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun StatsStrip(stats: HistoryStats) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatCell("${stats.total}", "spots saved", Modifier.weight(1f))
        StatCell("${stats.last30Days}", "last 30 days", Modifier.weight(1f))
        StatCell(stats.topFloor ?: "–", "usual floor", Modifier.weight(1f))
    }
}

@Composable
private fun StatCell(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.medium)
            .padding(vertical = 12.dp, horizontal = 8.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}
