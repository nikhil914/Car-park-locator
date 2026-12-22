package com.realworldmagic.parkpin.ui.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.realworldmagic.parkpin.domain.GeoMath
import com.realworldmagic.parkpin.domain.GeoPoint
import com.realworldmagic.parkpin.ui.components.LocationPermissions
import com.realworldmagic.parkpin.ui.components.hasAnyPermission
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection

/** Zoomed out further than this, one finger width covers several streets. */
private const val MIN_PLACE_ZOOM = 14.0
private const val WORLD_ZOOM = 3.0

/** The pin stays in the middle of the screen and the map moves under it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovePinScreen(spotId: Long, onBack: () -> Unit) {
    val context = LocalContext.current
    val locationAllowed = remember { hasAnyPermission(context, LocationPermissions) }
    val vm: MapViewModel = viewModel(key = "move-$spotId", factory = MapViewModel.factory(spotId, locationAllowed))
    val ui by vm.state.collectAsStateWithLifecycle()
    val carColor = MaterialTheme.colorScheme.primary.toArgb()
    val userColor = Color(0xFF1A73E8).toArgb()
    val density = context.resources.displayMetrics.density

    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    // Latitude, longitude, zoom. Null until the map was centred on something or moved by hand.
    var camera by rememberSaveable { mutableStateOf<DoubleArray?>(null) }
    var saving by remember { mutableStateOf(false) }

    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context).apply {
            onCreate(null)
            getMapAsync { m ->
                m.setMinZoomPreference(WORLD_ZOOM)
                m.setMaxZoomPreference(20.0)
                val start = camera
                m.cameraPosition = CameraPosition.Builder()
                    .apply { if (start != null) target(LatLng(start[0], start[1])) }
                    .zoom(start?.get(2) ?: WORLD_ZOOM)
                    .build()
                var placed = start != null
                m.addOnCameraMoveStartedListener { reason ->
                    if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) placed = true
                }
                m.addOnCameraIdleListener {
                    val target = m.cameraPosition.target
                    if (target != null && (placed || camera != null)) {
                        camera = doubleArrayOf(target.latitude, target.longitude, m.cameraPosition.zoom)
                    }
                }
                map = m
                m.setStyle(Style.Builder().fromUri(MapStyle.STYLE_URL)) { s ->
                    addOverlays(s, carColor, userColor, density)
                    style = s
                }
            }
        }
    }
    MapViewLifecycle(mapView)

    val online = rememberOnline(context)
    LaunchedEffect(online) { MapLibre.setConnected(online) }

    fun centerOn(point: GeoPoint) {
        val m = map ?: return
        camera = doubleArrayOf(point.lat, point.lng, DEFAULT_ZOOM)
        m.moveCamera(CameraUpdateFactory.newLatLngZoom(point.toLatLng(), DEFAULT_ZOOM))
    }

    LaunchedEffect(map, ui.spot, ui.fix) {
        if (map == null || camera != null) return@LaunchedEffect
        val target = ui.spot?.takeIf { it.hasLocation }?.point ?: ui.fix?.point
        if (target != null) centerOn(target)
    }
    LaunchedEffect(style, ui.fix) {
        style?.setCollection(
            SRC_USER,
            ui.fix?.let { FeatureCollection.fromFeature(Feature.fromGeometry(it.point.toPoint())) } ?: EMPTY,
        )
    }

    val placedAt = camera?.let { GeoPoint(it[0], it[1]) }
    val zoomedIn = (camera?.get(2) ?: 0.0) >= MIN_PLACE_ZOOM
    val fromYou = placedAt?.let { p -> ui.fix?.let { GeoMath.distanceMeters(it.point, p) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Move car pin", modifier = Modifier.semantics { heading() }) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Column(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        when {
                            ui.loaded && ui.spot == null -> "This spot no longer exists."
                            placedAt == null -> "Move the map until the pin is on your car."
                            !zoomedIn -> "Zoom in to place the pin on your car."
                            fromYou != null ->
                                "The pin is " + GeoMath.formatDistance(fromYou, ui.settings.useMetric) + " from where you are now."
                            else -> "Move the map until the pin is on your car."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    if (ui.fix != null) {
                        OutlinedButton(
                            onClick = { ui.fix?.let { centerOn(it.point) } },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.MyLocation, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Use my location")
                        }
                    }
                    Button(
                        onClick = {
                            placedAt?.let {
                                saving = true
                                vm.moveCar(it, onDone = onBack)
                            }
                        },
                        enabled = ui.spot != null && placedAt != null && zoomedIn && !saving,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) {
                        Icon(Icons.Filled.Check, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Save pin here")
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
            // The icon's tip is 22/24 down, so shift it up until the tip is on the map centre.
            Icon(
                Icons.Filled.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center).offset(y = (-23).dp).size(56.dp),
            )
            if (!online) {
                Box(Modifier.align(Alignment.TopCenter).padding(12.dp)) { OfflineBanner() }
            }
            Text(
                MapStyle.ATTRIBUTION,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
            )
        }
    }
}
