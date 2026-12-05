package de.towermapbw.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PointF
import android.view.Gravity
import android.view.View
import android.widget.TextView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import de.towermapbw.data.Tower
import de.towermapbw.data.MARKER_EMOJIS
import de.towermapbw.data.markerEmojiImageId
import de.towermapbw.ui.heightColor

private const val SOURCE_ID = "tower-source"
private const val EMOJI_SOURCE_ID = "tower-emoji-source"
private const val TOWER_LAYER_ID = "tower-circles"
private const val EMOJI_LAYER_ID = "tower-emojis"
private const val CLUSTER_LAYER_ID = "tower-clusters"
private const val CLUSTER_COUNT_ID = "tower-cluster-count"

@Composable
fun TowerMapView(
    towers: List<Tower>,
    mapStyle: MapStyle,
    onTowerSelected: (Tower) -> Unit,
    onMapTapped: (Double, Double) -> Unit,
    onMapReady: (MapLibreMap) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestTowers = rememberUpdatedState(towers)
    val latestStyle = rememberUpdatedState(mapStyle)
    val selectTower = rememberUpdatedState(onTowerSelected)
    val tapMap = rememberUpdatedState(onMapTapped)
    val ready = rememberUpdatedState(onMapReady)
    val mapView = androidx.compose.runtime.remember {
        MapView(context).also { view ->
            view.onCreate(null)
            view.getMapAsync { map ->
                map.uiSettings.isCompassEnabled = false
                map.uiSettings.isAttributionEnabled = true
                map.cameraPosition = CameraPosition.Builder()
                    .target(LatLng(48.55, 9.0))
                    .zoom(7.0)
                    .build()
                ready.value(map)
                map.addOnMapClickListener { point ->
                    val screenPoint = map.projection.toScreenLocation(point)
                    val clustered = map.queryRenderedFeatures(screenPoint, CLUSTER_LAYER_ID).isNotEmpty()
                    if (clustered) {
                        map.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.newLatLngZoom(point, map.cameraPosition.zoom + 2.0))
                    } else {
                        val hit = map.queryRenderedFeatures(screenPoint, TOWER_LAYER_ID).firstOrNull()
                            ?: map.queryRenderedFeatures(screenPoint, EMOJI_LAYER_ID).firstOrNull()
                        val id = hit?.getNumberProperty("tower_id")?.toLong()
                        val tower = latestTowers.value.firstOrNull { it.id == id }
                        if (tower != null) selectTower.value(tower) else tapMap.value(point.latitude, point.longitude)
                    }
                    true
                }
                setStyle(context, map, latestStyle.value, latestTowers.value)
            }
        }
    }

    AndroidView(factory = { mapView }, modifier = modifier)

    LaunchedEffect(towers) {
        mapView.getMapAsync { map -> updateSource(map, towers) }
    }
    LaunchedEffect(mapStyle) {
        mapView.getMapAsync { map -> setStyle(context, map, mapStyle, latestTowers.value) }
    }

    DisposableEffect(mapView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }
}

private fun setStyle(context: Context, map: MapLibreMap, mapStyle: MapStyle, towers: List<Tower>) {
    val builder = if (mapStyle.styleJson.startsWith("http")) {
        org.maplibre.android.maps.Style.Builder().fromUri(mapStyle.styleJson)
    } else {
        org.maplibre.android.maps.Style.Builder().fromJson(mapStyle.styleJson)
    }
    map.setStyle(builder) { style ->
        MARKER_EMOJIS.forEach { emoji ->
            style.addImage(markerEmojiImageId(emoji), renderEmoji(context, emoji))
        }
        val unmarkedFeatures = towers
            .filter { it.markerEmoji !in MARKER_EMOJIS }
            .map(::toFeature)
        val emojiFeatures = towers
            .filter { it.markerEmoji in MARKER_EMOJIS }
            .map(::toFeature)
        val source = GeoJsonSource(
            SOURCE_ID,
            FeatureCollection.fromFeatures(unmarkedFeatures),
            GeoJsonOptions().withCluster(true).withClusterRadius(36).withClusterMaxZoom(12)
        )
        val emojiSource = GeoJsonSource(
            EMOJI_SOURCE_ID,
            FeatureCollection.fromFeatures(emojiFeatures)
        )
        style.addSource(source)
        style.addSource(emojiSource)
        style.addLayer(
            CircleLayer(CLUSTER_LAYER_ID, SOURCE_ID).withFilter(Expression.has("point_count")).withProperties(
                circleColor("#10B8CE"), circleRadius(18f), circleStrokeColor("#071017"), circleStrokeWidth(2f)
            )
        )
        style.addLayer(
            SymbolLayer(CLUSTER_COUNT_ID, SOURCE_ID).withFilter(Expression.has("point_count")).withProperties(
                textField(Expression.toString(Expression.get("point_count"))), textSize(11f), textColor("#071017")
            )
        )
        style.addLayer(
            CircleLayer(TOWER_LAYER_ID, SOURCE_ID).withFilter(
                Expression.all(Expression.not(Expression.has("point_count")), Expression.not(Expression.has("marker_icon")))
            ).withProperties(
                circleColor(Expression.get("color")), circleRadius(7f), circleStrokeColor("#081117"), circleStrokeWidth(1.5f)
            )
        )
        style.addLayer(
            SymbolLayer(EMOJI_LAYER_ID, EMOJI_SOURCE_ID).withFilter(
                Expression.has("marker_icon")
            ).withProperties(
                iconImage(Expression.get("marker_icon")),
                iconSize(1.15f),
                iconAllowOverlap(true),
                iconIgnorePlacement(true)
            )
        )
    }
}

private fun updateSource(map: MapLibreMap, towers: List<Tower>) {
    map.getStyle { style ->
        style.getSourceAs<GeoJsonSource>(SOURCE_ID)?.setGeoJson(
            FeatureCollection.fromFeatures(
                towers.filter { it.markerEmoji !in MARKER_EMOJIS }.map(::toFeature)
            )
        )
        style.getSourceAs<GeoJsonSource>(EMOJI_SOURCE_ID)?.setGeoJson(
            FeatureCollection.fromFeatures(
                towers.filter { it.markerEmoji in MARKER_EMOJIS }.map(::toFeature)
            )
        )
    }
}

private fun toFeature(tower: Tower): Feature = Feature.fromGeometry(
    Point.fromLngLat(tower.longitude, tower.latitude)
).apply {
    addNumberProperty("tower_id", tower.id)
    addStringProperty("color", tower.customColor?.let { String.format("#%06X", 0xFFFFFF and it) } ?: heightColor(tower.heightMeters))
    if (tower.markerEmoji in MARKER_EMOJIS) addStringProperty("marker_icon", markerEmojiImageId(tower.markerEmoji))
}

private fun renderEmoji(context: Context, emoji: String): Bitmap {
    val size = (48 * context.resources.displayMetrics.density).toInt()
    val textView = TextView(context).apply {
        text = emoji
        gravity = Gravity.CENTER
        textSize = 29f
        includeFontPadding = false
    }
    val measureSpec = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
    textView.measure(measureSpec, measureSpec)
    textView.layout(0, 0, size, size)
    return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { bitmap ->
        textView.draw(Canvas(bitmap))
    }
}