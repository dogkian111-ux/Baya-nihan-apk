package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NightShelter
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.location.GeoPointData
import com.example.location.LocationHelper
import com.example.model.CommunityReport
import com.example.model.HelpRequest
import com.example.model.ServiceCenter
import com.example.model.ServiceCenterType
import com.example.model.VerificationStatus
import com.example.ui.components.StatusPillChip
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CivicTeal
import com.example.ui.theme.ForestGreenPrimary
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.UiState
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

enum class MapLayerFilter(val label: String) {
    ALL("All"),
    REPORTS("Reports"),
    EVACUATION("Evacuation"),
    HEALTH("Health & Civic"),
    REQUESTS("Requests")
}

sealed class MapMarkerItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val lat: Double,
    val lng: Double,
    val badge: String,
    val tint: Color,
    val icon: ImageVector
) {
    class CenterMarker(val center: ServiceCenter, icon: ImageVector, tint: Color) :
        MapMarkerItem(
            id = "center_${center.id}",
            title = center.name,
            subtitle = "${center.address} • ${center.operatingHours}",
            lat = center.latitude,
            lng = center.longitude,
            badge = ServiceCenterType.fromWire(center.centerType).label,
            tint = tint,
            icon = icon
        )

    class ReportMarker(val report: CommunityReport, tint: Color) :
        MapMarkerItem(
            id = "report_${report.id}",
            title = report.title,
            subtitle = report.description,
            lat = report.latitude,
            lng = report.longitude,
            badge = VerificationStatus.fromWire(report.verificationStatus).label,
            tint = tint,
            icon = if (report.verificationStatus == VerificationStatus.VERIFIED.wire) {
                Icons.Filled.Verified
            } else {
                Icons.Filled.ReportProblem
            }
        )

    class RequestMarker(val request: HelpRequest) :
        MapMarkerItem(
            id = "req_${request.id}",
            title = request.title,
            subtitle = "${request.barangay} • Requested by ${request.authorName}",
            lat = request.latitude ?: LocationHelper.DEFAULT_BARANGAY_CENTER.latitude,
            lng = request.longitude ?: LocationHelper.DEFAULT_BARANGAY_CENTER.longitude,
            badge = "Aid Request",
            tint = ForestGreenPrimary,
            icon = Icons.Filled.Handshake
        )
}

@Composable
fun CommunityMapScreen(
    currentLocation: GeoPointData,
    reportsState: UiState<List<CommunityReport>>,
    requestsState: UiState<List<HelpRequest>>,
    centersState: UiState<List<ServiceCenter>>,
    onLocationUpdated: (GeoPointData) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedFilter by remember { mutableStateOf(MapLayerFilter.ALL) }
    var selectedMarker by remember { mutableStateOf<MapMarkerItem?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                LocationHelper.getCurrentLocation(context)?.let(onLocationUpdated)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (LocationHelper.hasLocationPermission(context)) {
            LocationHelper.getCurrentLocation(context)?.let(onLocationUpdated)
        }
    }

    val centers = (centersState as? UiState.Success)?.data.orEmpty()
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val requests = (requestsState as? UiState.Success)?.data.orEmpty()

    val markers = remember(selectedFilter, centers, reports, requests) {
        buildList {
            if (selectedFilter == MapLayerFilter.ALL || selectedFilter == MapLayerFilter.EVACUATION || selectedFilter == MapLayerFilter.HEALTH) {
                centers.forEach { center ->
                    val type = ServiceCenterType.fromWire(center.centerType)
                    val include = when (selectedFilter) {
                        MapLayerFilter.EVACUATION -> type == ServiceCenterType.EVACUATION_CENTER
                        MapLayerFilter.HEALTH -> type == ServiceCenterType.HEALTH_CENTER || type == ServiceCenterType.BARANGAY_HALL
                        else -> true
                    }
                    if (include) {
                        val (icon, tint) = when (type) {
                            ServiceCenterType.EVACUATION_CENTER -> Icons.Filled.NightShelter to AlertRed
                            ServiceCenterType.HEALTH_CENTER -> Icons.Filled.LocalHospital to CivicTeal
                            ServiceCenterType.BARANGAY_HALL -> Icons.Filled.AccountBalance to ForestGreenPrimary
                        }
                        add(MapMarkerItem.CenterMarker(center, icon, tint))
                    }
                }
            }
            if (selectedFilter == MapLayerFilter.ALL || selectedFilter == MapLayerFilter.REPORTS) {
                reports.forEach { report ->
                    val status = VerificationStatus.fromWire(report.verificationStatus)
                    val tint = when (status) {
                        VerificationStatus.VERIFIED, VerificationStatus.RESOLVED -> CivicTeal
                        VerificationStatus.PENDING -> WarningAmber
                        VerificationStatus.REJECTED -> AlertRed
                    }
                    add(MapMarkerItem.ReportMarker(report, tint))
                }
            }
            if (selectedFilter == MapLayerFilter.ALL || selectedFilter == MapLayerFilter.REQUESTS) {
                requests.filter { it.latitude != null && it.longitude != null }.forEach { req ->
                    add(MapMarkerItem.RequestMarker(req))
                }
            }
        }
    }

    val centerLat = currentLocation.latitude
    val centerLng = currentLocation.longitude

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Filter header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Interactive Community Map",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = if (currentLocation.isLiveGps) {
                                String.format(
                                    Locale.US,
                                    "Live GPS: %.4f, %.4f",
                                    currentLocation.latitude,
                                    currentLocation.longitude
                                )
                            } else {
                                "Barangay San Isidro Grid • Tap Locate for GPS"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPillChip(
                        label = "${markers.size} Pins",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MapLayerFilter.entries) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) }
                        )
                    }
                }
            }
        }

        // Interactive Pan/Zoom Civic Map Canvas
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        zoom = (zoom * gestureZoom).coerceIn(0.8f, 3.0f)
                        panOffset = Offset(
                            x = (panOffset.x + pan.x).coerceIn(-500f, 500f),
                            y = (panOffset.y + pan.y).coerceIn(-500f, 500f)
                        )
                    }
                }
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            val mapSpanDeg = 0.012 / zoom

            Canvas(modifier = Modifier.fillMaxSize()) {
                // Soft terrain background
                drawRect(color = Color(0xFFEBF2EC))

                // Minor grid lines
                val gridStep = 72f * zoom
                var x = (panOffset.x % gridStep)
                while (x < size.width) {
                    drawLine(
                        color = Color(0xFFD6E2D8),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.5f
                    )
                    x += gridStep
                }
                var y = (panOffset.y % gridStep)
                while (y < size.height) {
                    drawLine(
                        color = Color(0xFFD6E2D8),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.5f
                    )
                    y += gridStep
                }

                // San Isidro Creek ribbon
                val creekPath = Path().apply {
                    moveTo(0f, size.height * 0.25f + panOffset.y)
                    cubicTo(
                        size.width * 0.35f + panOffset.x,
                        size.height * 0.38f + panOffset.y,
                        size.width * 0.65f + panOffset.x,
                        size.height * 0.58f + panOffset.y,
                        size.width,
                        size.height * 0.72f + panOffset.y
                    )
                }
                drawPath(
                    path = creekPath,
                    color = Color(0xFF93C5FD).copy(alpha = 0.65f),
                    style = Stroke(width = 16f * zoom, cap = StrokeCap.Round)
                )

                // Primary Barangay Avenues
                drawLine(
                    color = Color.White,
                    start = Offset(size.width * 0.5f + panOffset.x, 0f),
                    end = Offset(size.width * 0.5f + panOffset.x, size.height),
                    strokeWidth = 12f * zoom
                )
                drawLine(
                    color = Color.White,
                    start = Offset(0f, size.height * 0.5f + panOffset.y),
                    end = Offset(size.width, size.height * 0.5f + panOffset.y),
                    strokeWidth = 12f * zoom
                )

                // User GPS position indicator
                val userX = widthPx / 2f + panOffset.x
                val userY = heightPx / 2f + panOffset.y
                drawCircle(
                    color = Color(0xFF2563EB).copy(alpha = 0.18f),
                    radius = 28f * zoom,
                    center = Offset(userX, userY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 11f,
                    center = Offset(userX, userY)
                )
                drawCircle(
                    color = Color(0xFF2563EB),
                    radius = 7f,
                    center = Offset(userX, userY)
                )
            }

            // Interactive Pin Overlays
            markers.forEach { marker ->
                val dx = ((marker.lng - centerLng) / mapSpanDeg).toFloat() * widthPx * 0.55f
                val dy = (-(marker.lat - centerLat) / mapSpanDeg).toFloat() * heightPx * 0.55f
                val px = (widthPx / 2f + panOffset.x + dx).roundToInt()
                val py = (heightPx / 2f + panOffset.y + dy).roundToInt()

                if (px in -40..(widthPx.toInt() + 40) && py in -40..(heightPx.toInt() + 40)) {
                    Surface(
                        color = marker.tint,
                        shape = CircleShape,
                        shadowElevation = 4.dp,
                        border = BorderStroke(2.dp, Color.White),
                        modifier = Modifier
                            .offset { IntOffset(px - 22, py - 22) }
                            .size(44.dp)
                            .clickable { selectedMarker = marker }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = marker.icon,
                                contentDescription = marker.title,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Legend Pill
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(Color(0xFF2563EB), "You")
                    LegendDot(CivicTeal, "Verified / Health")
                    LegendDot(WarningAmber, "Pending")
                    LegendDot(AlertRed, "Evac")
                }
            }

            // Locate Me FAB
            FloatingActionButton(
                onClick = {
                    zoom = 1f
                    panOffset = Offset.Zero
                    if (LocationHelper.hasLocationPermission(context)) {
                        scope.launch {
                            LocationHelper.getCurrentLocation(context)?.let(onLocationUpdated)
                        }
                    } else {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            )
                        )
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("map_locate_fab")
            ) {
                Icon(Icons.Filled.MyLocation, contentDescription = "Center on my GPS location")
            }

            // Selected Pin Detail Card
            selectedMarker?.let { marker ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(14.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPillChip(
                                label = marker.badge,
                                containerColor = marker.tint.copy(alpha = 0.14f),
                                contentColor = marker.tint,
                                icon = marker.icon
                            )
                            IconButton(
                                onClick = { selectedMarker = null },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close pin details")
                            }
                        }
                        Text(
                            text = marker.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = marker.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = LocationHelper.formatDistance(
                                    currentLocation.latitude,
                                    currentLocation.longitude,
                                    marker.lat,
                                    marker.lng
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Button(
                                onClick = {
                                    val uri = Uri.parse(
                                        "geo:${marker.lat},${marker.lng}?q=${marker.lat},${marker.lng}(${Uri.encode(marker.title)})"
                                    )
                                    val intent = Intent(Intent.ACTION_VIEW, uri)
                                    runCatching { context.startActivity(intent) }
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Directions")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
