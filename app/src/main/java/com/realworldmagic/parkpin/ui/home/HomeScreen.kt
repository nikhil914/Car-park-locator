package com.realworldmagic.parkpin.ui.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.realworldmagic.parkpin.data.AppSettings
import com.realworldmagic.parkpin.domain.GeoMath
import com.realworldmagic.parkpin.domain.ParkingSpot
import com.realworldmagic.parkpin.domain.ParkingTimes
import com.realworldmagic.parkpin.location.CaptureResult
import com.realworldmagic.parkpin.ui.components.AccuracyBadge
import com.realworldmagic.parkpin.ui.components.LocationPermissions
import com.realworldmagic.parkpin.ui.components.MeterRing
import com.realworldmagic.parkpin.ui.components.StatusColors
import com.realworldmagic.parkpin.ui.components.StatusPill
import com.realworldmagic.parkpin.ui.components.UnusedAppRestrictions
import com.realworldmagic.parkpin.ui.components.hasAnyPermission
import com.realworldmagic.parkpin.ui.components.rememberUnusedAppRestrictions
import com.realworldmagic.parkpin.ui.theme.StatusSoon
import com.realworldmagic.parkpin.ui.util.formatAgo
import com.realworldmagic.parkpin.ui.util.formatTime
import com.realworldmagic.parkpin.ui.util.openAppSettings
import com.realworldmagic.parkpin.ui.util.shareSpot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onGuide: (Long) -> Unit,
    onAr: (Long) -> Unit,
    onMap: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onMovePin: (Long) -> Unit,
    offerSaveWithoutGps: Boolean = false,
    onOfferShown: () -> Unit = {},
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val spot by viewModel.activeSpot.collectAsStateWithLifecycle()
    val lastSpot by viewModel.lastSpot.collectAsStateWithLifecycle()
    val capture by viewModel.capture.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val savedCount by viewModel.savedCount.collectAsStateWithLifecycle()
    val unusedApp = rememberUnusedAppRestrictions()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    var confirmFound by rememberSaveable { mutableStateOf(false) }
    var confirmReplace by rememberSaveable { mutableStateOf(false) }
    var showDetails by rememberSaveable { mutableStateOf(false) }
    var staleDismissedFor by rememberSaveable { mutableLongStateOf(0L) }
    // Save events already reacted to, so rotation / returning to Home does not replay them.
    var handledSaveEvent by rememberSaveable { mutableIntStateOf(capture.savedEvent) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) {
            permissionDenied = false
            viewModel.saveSpotHere()
        } else {
            permissionDenied = true
        }
    }

    // Without this permission (API 33+) the meter reminder is dropped silently.
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) scope.launch { snackbar.showSnackbar("Notifications are off, so ParkPin can't remind you about the meter.") }
    }

    fun startSave() {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (hasAnyPermission(context, LocationPermissions)) viewModel.saveSpotHere()
        else permissionLauncher.launch(LocationPermissions.toTypedArray())
    }

    LaunchedEffect(offerSaveWithoutGps) {
        if (offerSaveWithoutGps) {
            viewModel.offerSaveWithoutGps()
            onOfferShown()
        }
    }
    LaunchedEffect(capture.savedEvent) {
        if (capture.savedEvent > handledSaveEvent) {
            handledSaveEvent = capture.savedEvent
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            showDetails = true
        }
    }
    LaunchedEffect(capture.message) {
        capture.message?.let {
            snackbar.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    // Ticks the "parked for" readout; minute resolution is enough.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = {
                Column {
                    Text("ParkPin", fontWeight = FontWeight.Black)
                    Text(
                        if (spot != null) "Your car is saved" else "Where did I park?",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            })
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val current = spot
            if (current == null || capture.capturing) {
                Spacer(Modifier.height(if (current == null) 32.dp else 8.dp))
                ParkButton(
                    capturing = capture.capturing,
                    liveAccuracyM = capture.liveAccuracyM,
                    useMetric = settings.useMetric,
                    size = 240.dp,
                    onClick = {
                        when {
                            capture.capturing -> viewModel.cancelCapture()
                            current != null -> confirmReplace = true
                            else -> startSave()
                        }
                    },
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    if (capture.capturing) "Getting the best GPS fix…" else "Tap when you leave your car",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Works offline: GPS and compass only. Nothing leaves your phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            AnimatedVisibility(permissionDenied) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 16.dp)) {
                    Text(
                        "Location permission is needed to remember where you parked.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = { context.openAppSettings() }) { Text("Open settings") }
                    TextButton(onClick = { viewModel.offerSaveWithoutGps() }) { Text("Save without location") }
                }
            }
            AnimatedVisibility(capture.lastSaveMock && current != null) {
                Banner(
                    icon = Icons.Filled.Warning,
                    text = "Mock location detected. The saved position may not be where your car really is.",
                    container = MaterialTheme.colorScheme.errorContainer,
                    content = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            if (current != null) {
                val stale = ParkingTimes.isStale(current.savedAtMs, now) && staleDismissedFor != current.id
                AnimatedVisibility(stale) {
                    StaleBanner(
                        savedAtMs = current.savedAtMs,
                        onStillHere = { staleDismissedFor = current.id },
                        onFound = { confirmFound = true },
                    )
                }
                ParkedHero(spot = current, settings = settings, nowMs = now, onEdit = { onEdit(current.id) })
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { if (current.hasLocation) onGuide(current.id) else onMovePin(current.id) },
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Icon(if (current.hasLocation) Icons.Filled.Explore else Icons.Filled.AddLocationAlt, null)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (current.hasLocation) "Guide me back" else "Place car on map",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                if (current.hasLocation && current.accuracyM > CaptureResult.APPROXIMATE_ACCURACY_M) {
                    TextButton(onClick = { onMovePin(current.id) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.Map, null)
                        Spacer(Modifier.width(6.dp))
                        Text("GPS was weak. Check the pin")
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (current.hasLocation) ActionTile(Icons.Filled.Map, "Map", Modifier.weight(1f)) { onMap(current.id) }
                    if (settings.arEnabled && current.hasLocation) ActionTile(Icons.Filled.ViewInAr, "AR view", Modifier.weight(1f)) { onAr(current.id) }
                    ActionTile(Icons.Filled.Share, "Share", Modifier.weight(1f)) { shareSpot(context, current) }
                    ActionTile(Icons.Filled.Edit, "Details", Modifier.weight(1f)) { onEdit(current.id) }
                }
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(onClick = { confirmFound = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Icon(Icons.Filled.CheckCircle, null); Spacer(Modifier.width(8.dp)); Text("Found my car")
                }
                TextButton(onClick = { confirmReplace = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.AddLocationAlt, null); Spacer(Modifier.width(6.dp)); Text("Parked somewhere else? Save a new spot")
                }
            } else if (!capture.capturing) {
                Spacer(Modifier.height(24.dp))
                lastSpot?.let { last ->
                    LastSpotCard(last, onRepark = { viewModel.reparkAt(last) }, onGuide = { onGuide(last.id) })
                    Spacer(Modifier.height(12.dp))
                }
                TipsCard()
            }
            if (unusedApp.active && savedCount >= UNUSED_APP_TIP_MIN_SAVES && !settings.unusedAppTipDismissed) {
                Spacer(Modifier.height(12.dp))
                UnusedAppCard(unusedApp, onDismiss = viewModel::dismissUnusedAppTip)
            }
        }
    }

    if (showDetails && spot != null) {
        QuickDetailsSheet(
            spot = spot!!,
            onDismiss = { showDetails = false },
            onSave = { floor, note, meter ->
                showDetails = false
                viewModel.saveQuickDetails(floor, note, meter)
                if (meter != null && meter > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onMore = {
                showDetails = false
                spot?.let { onEdit(it.id) }
            },
        )
    }

    if (capture.offerSaveWithoutGps && !capture.capturing) {
        AlertDialog(
            onDismissRequest = viewModel::dismissSaveWithoutGps,
            title = { Text("Save without a location?") },
            text = {
                Text(
                    "ParkPin has no location to save. You can still save the floor, a note and a photo, and place " +
                        "the car on the map later." +
                        if (spot != null) " Your current spot moves to history." else "",
                )
            },
            confirmButton = { Button(onClick = viewModel::saveWithoutGps) { Text("Save anyway") } },
            dismissButton = { TextButton(onClick = viewModel::dismissSaveWithoutGps) { Text("Cancel") } },
        )
    }

    if (confirmFound) {
        AlertDialog(
            onDismissRequest = { confirmFound = false },
            icon = { Icon(Icons.Filled.CheckCircle, null) },
            title = { Text("Found your car?") },
            text = { Text("This clears the active spot. It stays in your history.") },
            confirmButton = {
                Button(onClick = {
                    confirmFound = false
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.foundMyCar()
                }) { Text("Found it") }
            },
            dismissButton = { TextButton(onClick = { confirmFound = false }) { Text("Cancel") } },
        )
    }
    if (confirmReplace) {
        AlertDialog(
            onDismissRequest = { confirmReplace = false },
            title = { Text("Save a new spot?") },
            text = { Text("Your current spot moves to history and this location becomes active.") },
            confirmButton = {
                Button(onClick = { confirmReplace = false; startSave() }) { Text("Save here") }
            },
            dismissButton = { TextButton(onClick = { confirmReplace = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ParkButton(
    capturing: Boolean,
    liveAccuracyM: Float?,
    useMetric: Boolean,
    size: Dp,
    onClick: () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (capturing) 1000 else 2200, easing = LinearEasing), RepeatMode.Restart),
        label = "ring",
    )
    val breathe by transition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe",
    )
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val label = when {
        capturing -> "Saving parking location. Tap to cancel."
        else -> "I parked here. Save current location."
    }
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size * 1.35f)) {
        Canvas(Modifier.matchParentSize()) {
            val maxR = this.size.minDimension / 2f
            val baseR = maxR / 1.35f
            for (k in 0 until 2) {
                val p = (pulse + k * 0.5f) % 1f
                drawCircle(
                    primary.copy(alpha = (1f - p) * 0.45f),
                    radius = baseR + (maxR - baseR) * p,
                    style = Stroke(width = 6f),
                )
            }
        }
        Surface(
            shape = CircleShape,
            shadowElevation = 12.dp,
            color = Color.Transparent,
            modifier = Modifier
                .size(size)
                .scale(if (capturing) 1f else breathe)
                .clip(CircleShape)
                .semantics {
                    role = Role.Button
                    contentDescription = label
                }
                .clickable(onClick = onClick),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().background(Brush.linearGradient(listOf(primary, secondary))),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (capturing) {
                        CircularProgressIndicator(color = onPrimary, modifier = Modifier.size(size / 4))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            liveAccuracyM?.let { "±" + GeoMath.formatDistance(it.toDouble(), useMetric) } ?: "Locating…",
                            color = onPrimary,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                        )
                        Text("Tap to cancel", color = onPrimary.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
                    } else {
                        Icon(Icons.Filled.DirectionsCar, null, tint = onPrimary, modifier = Modifier.size(size / 4))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "I parked\nhere",
                            color = onPrimary,
                            textAlign = TextAlign.Center,
                            style = if (size > 200.dp) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
            }
        }
    }
}


/** Gradient hero: car, "parked for", floor badge, note, accuracy and meter ring. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParkedHero(spot: ParkingSpot, settings: AppSettings, nowMs: Long, onEdit: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primaryContainer
    val secondary = MaterialTheme.colorScheme.secondaryContainer
    val on = MaterialTheme.colorScheme.onPrimaryContainer
    Box(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(listOf(primary, secondary)))
            .padding(20.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(48.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.DirectionsCar, null, tint = MaterialTheme.colorScheme.onPrimary) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Your car", style = MaterialTheme.typography.titleLarge, color = on, modifier = Modifier.semantics { heading() })
                    Text(
                        "Parked for ${ParkingTimes.elapsedText(spot.savedAtMs, nowMs)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = on,
                    )
                    Text(
                        "Saved ${formatTime(spot.savedAtMs)} · ${formatAgo(spot.savedAtMs, nowMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = on.copy(alpha = 0.8f),
                    )
                }
                spot.floorLabel?.takeIf { it.isNotBlank() }?.let { FloorBadge(it) }
            }
            if (spot.note.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(spot.note, style = MaterialTheme.typography.bodyLarge, color = on, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when {
                        !spot.hasLocation ->
                            StatusPill("No GPS location", Icons.Filled.LocationOff, StatusColors.poor())
                        spot.placedByHand -> StatusPill("Set on map", Icons.Filled.Map, StatusColors.good())
                        else -> AccuracyBadge(spot.accuracyM, settings.useMetric)
                    }
                    if (spot.meterExpiresAtMs == null) {
                        Surface(
                            onClick = onEdit,
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Schedule, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add meter timer", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
                spot.meterExpiresAtMs?.let { expires ->
                    Spacer(Modifier.width(8.dp))
                    MeterRing(
                        startMs = spot.savedAtMs,
                        expiresAtMs = expires,
                        size = 104.dp,
                        modifier = Modifier.clip(CircleShape).clickable(onClickLabel = "edit meter", onClick = onEdit),
                    )
                }
            }
        }
    }
}

@Composable
private fun FloorBadge(floor: String) {
    Column(
        Modifier
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) { contentDescription = "Floor $floor" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Filled.Layers, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Text(
            floor,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 72.dp),
        )
    }
}

@Composable
private fun ActionTile(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.heightIn(min = 76.dp),
    ) {
        Column(
            Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Banner(icon: ImageVector, text: String, container: Color, content: Color) {
    Card(
        colors = CardDefaults.cardColors(containerColor = container),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = content)
            Spacer(Modifier.width(10.dp))
            Text(text, color = content)
        }
    }
}

@Composable
private fun StaleBanner(savedAtMs: Long, onStillHere: () -> Unit, onFound: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = StatusSoon.copy(alpha = 0.18f)),
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.History, null, tint = StatusSoon)
                Spacer(Modifier.width(10.dp))
                Text("Still parked here?", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "This spot was saved ${formatAgo(savedAtMs)}. If you've moved the car, mark it found.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onStillHere) { Text("Still here") }
                TextButton(onClick = onFound) { Text("I moved it") }
            }
        }
    }
}

@Composable
private fun LastSpotCard(spot: ParkingSpot, onRepark: () -> Unit, onGuide: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Last time", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            val details = listOfNotNull(
                spot.floorLabel?.takeIf { it.isNotBlank() }?.let { "Floor $it" },
                spot.note.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            Text("Parked ${formatAgo(spot.savedAtMs)}", style = MaterialTheme.typography.titleMedium)
            if (details.isNotEmpty()) {
                Text(details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onRepark) {
                    Icon(Icons.Filled.Replay, null); Spacer(Modifier.width(6.dp)); Text("Parked there again")
                }
                if (spot.hasLocation) TextButton(onClick = onGuide) { Text("Guide") }
            }
        }
    }
}

/** Shown once the app has proved useful, not on first launch. */
private const val UNUSED_APP_TIP_MIN_SAVES = 3

@Composable
private fun UnusedAppCard(restrictions: UnusedAppRestrictions, onDismiss: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Keep ParkPin ready", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "If you don't use ParkPin for a few months, Android can take away its permissions. To prevent that, " +
                    "turn off \"${restrictions.switchName}\".",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                TextButton(onClick = onDismiss) { Text("Not now") }
                FilledTonalButton(onClick = restrictions.openSettings) { Text("Open setting") }
            }
        }
    }
}

@Composable
private fun TipsCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Tips", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Tip(Icons.Filled.Layers, "In a garage? Add the floor right after saving. ParkPin also estimates it with the barometer.")
            Tip(Icons.Filled.Schedule, "Set a meter timer to get a reminder before it runs out.")
            Tip(Icons.Filled.DirectionsCar, "Add the Quick Settings tile or widget to save without opening the app.")
        }
    }
}

@Composable
private fun Tip(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
