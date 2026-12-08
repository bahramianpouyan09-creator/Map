package de.towermapbw

import android.content.Context
import android.graphics.PointF
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.offline.OfflineRegion
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

data class OfflineMapArea(
    val south: Double,
    val west: Double,
    val north: Double,
    val east: Double
) {
    fun contains(latitude: Double, longitude: Double): Boolean =
        latitude in south..north && longitude in west..east
}

object OfflineMapAreaStore {
    private const val PREFERENCES = "offline_map_areas"
    private const val KEY_AREAS = "completed_areas"

    fun load(context: Context): List<OfflineMapArea> {
        val saved = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getString(KEY_AREAS, null) ?: return emptyList()
        return try {
            val array = JSONArray(saved)
            (0 until array.length()).mapNotNull { index ->
                val area = array.optJSONObject(index) ?: return@mapNotNull null
                val south = area.optDouble("south", Double.NaN)
                val west = area.optDouble("west", Double.NaN)
                val north = area.optDouble("north", Double.NaN)
                val east = area.optDouble("east", Double.NaN)
                if (south.isFinite() && west.isFinite() && north.isFinite() && east.isFinite() &&
                    south <= north && west <= east
                ) OfflineMapArea(south, west, north, east) else null
            }
        } catch (failure: JSONException) {
            Log.e("SidequestMap", "Saved offline map areas are invalid", failure)
            emptyList()
        }
    }

    fun add(context: Context, area: OfflineMapArea) {
        val areas = load(context) + area
        val encoded = JSONArray().apply {
            areas.forEach {
                put(
                    JSONObject()
                        .put("south", it.south)
                        .put("west", it.west)
                        .put("north", it.north)
                        .put("east", it.east)
                )
            }
        }
        check(
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_AREAS, encoded.toString())
                .commit()
        ) { "Offline-Bereich konnte nicht lokal gespeichert werden." }
    }
}

@Composable
fun OfflineMapDownloadDialog(
    mapStyleUrl: String,
    onDismiss: () -> Unit,
    onDownloaded: (OfflineMapArea) -> Unit
) {
    val context = LocalContext.current
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var zoom by remember { mutableFloatStateOf(7f) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var message by remember { mutableStateOf("") }
    val mapView = remember(context) {
        MapView(context).also { view ->
            view.onCreate(null)
            view.onStart()
            view.onResume()
            view.getMapAsync { mapLibreMap ->
                map = mapLibreMap
                mapLibreMap.uiSettings.isAttributionEnabled = true
                mapLibreMap.uiSettings.isCompassEnabled = false
                mapLibreMap.uiSettings.isRotateGesturesEnabled = false
                mapLibreMap.uiSettings.isTiltGesturesEnabled = false
                mapLibreMap.cameraPosition = CameraPosition.Builder()
                    .target(LatLng(48.55, 9.0))
                    .zoom(7.0)
                    .build()
                mapLibreMap.setStyle(mapStyleUrl)
            }
        }
    }

    DisposableEffect(mapView) {
        onDispose {
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    AlertDialog(
        onDismissRequest = { if (!downloading) onDismiss() },
        title = { Text("Offline-Karte herunterladen") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Verschiebe und zoome die Karte. Der Bereich innerhalb des Rechtecks wird gespeichert.")
                Box(Modifier.fillMaxWidth().height(320.dp)) {
                    AndroidView(factory = { mapView }, modifier = Modifier.matchParentSize())
                    Canvas(Modifier.matchParentSize()) {
                        val left = size.width * 0.16f
                        val top = size.height * 0.19f
                        val right = size.width * 0.84f
                        val bottom = size.height * 0.81f
                        val shade = Color.Black.copy(alpha = 0.42f)
                        drawRect(shade, size = androidx.compose.ui.geometry.Size(size.width, top))
                        drawRect(shade, topLeft = androidx.compose.ui.geometry.Offset(0f, top), size = androidx.compose.ui.geometry.Size(left, bottom - top))
                        drawRect(shade, topLeft = androidx.compose.ui.geometry.Offset(right, top), size = androidx.compose.ui.geometry.Size(size.width - right, bottom - top))
                        drawRect(shade, topLeft = androidx.compose.ui.geometry.Offset(0f, bottom), size = androidx.compose.ui.geometry.Size(size.width, size.height - bottom))
                        drawRect(
                            Color.White,
                            topLeft = androidx.compose.ui.geometry.Offset(left, top),
                            size = androidx.compose.ui.geometry.Size(right - left, bottom - top),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        enabled = !downloading,
                        onClick = {
                            map?.let {
                                it.animateCamera(CameraUpdateFactory.zoomOut())
                                zoom = (it.cameraPosition.zoom - 1.0).toFloat().coerceAtLeast(2f)
                            }
                        }
                    ) { Text("− Zoom heraus") }
                    Text("Zoom ${"%.1f".format(zoom)}", style = MaterialTheme.typography.labelLarge)
                    OutlinedButton(
                        enabled = !downloading,
                        onClick = {
                            map?.let {
                                it.animateCamera(CameraUpdateFactory.zoomIn())
                                zoom = (it.cameraPosition.zoom + 1.0).toFloat().coerceAtMost(15f)
                            }
                        }
                    ) { Text("+ Zoom hinein") }
                }
                if (downloading) {
                    CircularProgressIndicator(progress = { progress.coerceIn(0f, 1f) })
                    Text("Kartenkacheln werden geladen: ${(progress * 100).toInt()} %")
                }
                if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(
                enabled = !downloading && map != null,
                onClick = {
                    val currentMap = map ?: return@TextButton
                    val width = mapView.width.toFloat()
                    val height = mapView.height.toFloat()
                    if (width <= 0f || height <= 0f) {
                        message = "Karte ist noch nicht bereit. Bitte erneut versuchen."
                        return@TextButton
                    }
                    val northWest = currentMap.projection.fromScreenLocation(
                        PointF(width * 0.16f, height * 0.19f)
                    )
                    val southEast = currentMap.projection.fromScreenLocation(
                        PointF(width * 0.84f, height * 0.81f)
                    )
                    val area = OfflineMapArea(
                        south = southEast.latitude,
                        west = northWest.longitude,
                        north = northWest.latitude,
                        east = southEast.longitude
                    )
                    val minimumZoom = floor(currentMap.cameraPosition.zoom - 2.0).coerceAtLeast(2.0)
                    val maximumZoom = (minimumZoom + 4.0).coerceAtMost(16.0)
                    val estimatedTiles = estimateTiles(area, minimumZoom.toInt(), maximumZoom.toInt())
                    if (estimatedTiles > MAX_ESTIMATED_TILES) {
                        message = "Der Bereich ist zu groß. Zoome näher hinein und versuche es erneut."
                        return@TextButton
                    }

                    downloading = true
                    message = ""
                    progress = 0f
                    val definition = OfflineTilePyramidRegionDefinition(
                        mapStyleUrl,
                        LatLngBounds.from(area.north, area.east, area.south, area.west),
                        minimumZoom,
                        maximumZoom,
                        context.resources.displayMetrics.density
                    )
                    val metadata = JSONObject()
                        .put("name", "Sidequest-${System.currentTimeMillis()}")
                        .put("south", area.south)
                        .put("west", area.west)
                        .put("north", area.north)
                        .put("east", area.east)
                        .toString()
                        .toByteArray(StandardCharsets.UTF_8)
                    val completed = AtomicBoolean(false)
                    OfflineManager.getInstance(context).createOfflineRegion(
                        definition,
                        metadata,
                        object : OfflineManager.CreateOfflineRegionCallback {
                            override fun onCreate(region: OfflineRegion) {
                                region.setObserver(object : OfflineRegion.OfflineRegionObserver {
                                    override fun onStatusChanged(status: org.maplibre.android.offline.OfflineRegionStatus) {
                                        val ratio = if (status.isRequiredResourceCountPrecise && status.requiredResourceCount > 0) {
                                            status.completedResourceCount.toFloat() / status.requiredResourceCount
                                        } else {
                                            (status.completedResourceCount / (status.completedResourceCount + 100f)).toFloat()
                                        }
                                        progress = ratio.coerceIn(0f, 1f)
                                        if (status.isComplete && completed.compareAndSet(false, true)) {
                                            try {
                                                OfflineMapAreaStore.add(context, area)
                                                progress = 1f
                                                downloading = false
                                                onDownloaded(area)
                                            } catch (failure: IllegalStateException) {
                                                downloading = false
                                                message = failure.message ?: "Offline-Bereich konnte nicht gespeichert werden."
                                            } catch (failure: JSONException) {
                                                downloading = false
                                                message = failure.message ?: "Offline-Bereich konnte nicht gespeichert werden."
                                            } catch (failure: SecurityException) {
                                                downloading = false
                                                message = "Offline-Bereich konnte nicht lokal gespeichert werden."
                                            }
                                        }
                                    }

                                    override fun onError(error: org.maplibre.android.offline.OfflineRegionError) {
                                        downloading = false
                                        message = error.message ?: "Kartenkacheln konnten nicht geladen werden."
                                        region.setDownloadState(OfflineRegion.STATE_INACTIVE)
                                    }

                                    override fun mapboxTileCountLimitExceeded(limit: Long) {
                                        downloading = false
                                        message = "Das Kartenlimit wurde erreicht ($limit Kacheln). Zoome näher hinein."
                                        region.setDownloadState(OfflineRegion.STATE_INACTIVE)
                                    }
                                })
                                region.setDownloadState(OfflineRegion.STATE_ACTIVE)
                            }

                            override fun onError(error: String) {
                                downloading = false
                                message = error.ifBlank { "Offline-Kartenbereich konnte nicht erstellt werden." }
                            }
                        }
                    )
                }
            ) { Text(if (downloading) "Lädt …" else "Bereich herunterladen") }
        },
        dismissButton = {
            TextButton(enabled = !downloading, onClick = onDismiss) { Text("Schließen") }
        }
    )
}

private const val MAX_ESTIMATED_TILES = 5000

private fun estimateTiles(area: OfflineMapArea, minZoom: Int, maxZoom: Int): Long {
    var total = 0L
    for (zoom in minZoom..maxZoom) {
        val tileCount = 1 shl zoom
        val xWest = tileX(area.west, tileCount)
        val xEast = tileX(area.east, tileCount)
        val yNorth = tileY(area.north, tileCount)
        val ySouth = tileY(area.south, tileCount)
        total += (xEast - xWest + 1L) * (ySouth - yNorth + 1L)
    }
    return total
}

private fun tileX(longitude: Double, tileCount: Int): Int =
    floor((longitude + 180.0) / 360.0 * tileCount).toInt().coerceIn(0, tileCount - 1)

private fun tileY(latitude: Double, tileCount: Int): Int {
    val clamped = latitude.coerceIn(-85.05112878, 85.05112878)
    val radians = Math.toRadians(clamped)
    val value = (1.0 - ln(tan(radians) + 1.0 / kotlin.math.cos(radians)) / Math.PI) / 2.0
    return floor(value * tileCount).toInt().coerceIn(0, tileCount - 1)
}
