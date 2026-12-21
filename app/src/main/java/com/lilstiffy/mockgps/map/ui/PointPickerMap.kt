package com.lilstiffy.mockgps.map.ui

import android.content.Context
import android.view.Gravity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.lilstiffy.mockgps.core.geo.LatLng
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng as MapLibreLatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

// Liberty in both themes, recoloured by MapPalette. (OpenFreeMap's own "dark" style is near-black
// on a phone, with roads and labels hard to see.)
private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private const val MARKER_SOURCE_ID = "marker-source"
private const val MARKER_LAYER_ID = "marker-layer"
private const val MY_LOCATION_SOURCE_ID = "my-location-source"
private const val MY_LOCATION_HALO_LAYER_ID = "my-location-halo-layer"
private const val MY_LOCATION_DOT_LAYER_ID = "my-location-dot-layer"
private const val ZOOM = 15.0
private const val ANIMATION_MS = 1000
private const val MARKER_RED = 0xFFE53935.toInt()
private const val MARKER_STROKE = 0xFFFFFFFF.toInt()
private const val MY_LOCATION_BLUE = 0xFF1A73E8.toInt()

/** Lets callers move the camera of a [PointPickerMap]; a request made before the map is ready is kept. */
class MapCameraState {
    private var map: MapLibreMap? = null
    private var pending: Request? = null

    private class Request(val target: LatLng, val animate: Boolean)

    /** Moves the camera to [target], with an animation unless [animate] is false. */
    fun animateTo(target: LatLng, animate: Boolean = true) {
        val readyMap = map
        if (readyMap == null) pending = Request(target, animate) else readyMap.moveTo(target, animate)
    }

    internal fun attach(readyMap: MapLibreMap) {
        map = readyMap
        pending?.let { readyMap.moveTo(it.target, it.animate) }
        pending = null
    }

    internal fun detach() {
        map = null
    }

    private fun MapLibreMap.moveTo(target: LatLng, animate: Boolean) {
        val update = CameraUpdateFactory.newLatLngZoom(target.toMapLibre(), ZOOM)
        if (animate) animateCamera(update, ANIMATION_MS) else moveCamera(update)
    }
}

@Composable
fun rememberMapCameraState() = remember { MapCameraState() }

/**
 * A map showing one [marker]; tapping the map reports the tapped point through [onMapClick].
 * [myLocation], when known, is drawn as a blue you-are-here dot under the marker; it is not tappable.
 */
@Composable
fun PointPickerMap(
    marker: LatLng,
    darkTheme: Boolean,
    cameraState: MapCameraState,
    onMapClick: (LatLng) -> Unit,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp,
    myLocation: LatLng? = null,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentMarker by rememberUpdatedState(marker)
    val currentDark by rememberUpdatedState(darkTheme)
    val currentMyLocation by rememberUpdatedState(myLocation)
    val currentOnMapClick by rememberUpdatedState(onMapClick)
    val bottomMarginPx = with(LocalDensity.current) { bottomInset.roundToPx() }
    // The footer is measured after the first frame; the map may get ready after that update.
    val currentBottomMarginPx by rememberUpdatedState(bottomMarginPx)
    val sideMarginPx = with(LocalDensity.current) { 8.dp.roundToPx() }

    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        MapView(context)
    }
    val holder = remember { MapHolder(context.applicationContext) }

    DisposableEffect(mapView, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> mapView.onCreate(null)
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        // Adding the observer replays the events up to the host's current state.
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            cameraState.detach()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
            mapView.onDestroy()
        }
    }

    DisposableEffect(mapView) {
        mapView.getMapAsync { map ->
            map.cameraPosition = CameraPosition.Builder()
                .target(currentMarker.toMapLibre())
                .zoom(ZOOM)
                .build()
            map.uiSettings.isTiltGesturesEnabled = false
            map.uiSettings.isCompassEnabled = false
            map.uiSettings.isAttributionEnabled = true
            map.uiSettings.isLogoEnabled = true
            map.uiSettings.attributionGravity = Gravity.BOTTOM or Gravity.END
            map.uiSettings.logoGravity = Gravity.BOTTOM or Gravity.START
            map.addOnMapClickListener { point ->
                currentOnMapClick(point.toApp())
                true
            }
            holder.map = map
            holder.applyInsets(sideMarginPx, currentBottomMarginPx)
            holder.loadStyle(currentDark, currentMarker, currentMyLocation)
            cameraState.attach(map)
        }
        onDispose { holder.map = null }
    }

    AndroidView(
        modifier = modifier,
        factory = { mapView },
        update = {
            holder.applyInsets(sideMarginPx, bottomMarginPx)
            holder.loadStyle(darkTheme, marker, myLocation)
        },
    )
}

/** Owns the map's style and marker layer, and reapplies them when the theme or marker changes. */
private class MapHolder(private val context: Context) {
    var map: MapLibreMap? = null
    private var styleDark: Boolean? = null
    private var style: Style? = null
    private var latestMarker: LatLng? = null
    private var latestMyLocation: LatLng? = null

    /** Keeps the attribution and logo clear of the UI drawn over the bottom of the map. */
    fun applyInsets(side: Int, bottom: Int) {
        map?.uiSettings?.apply {
            setAttributionMargins(side, 0, side, bottom)
            setLogoMargins(side, 0, side, bottom)
        }
    }

    fun loadStyle(dark: Boolean, marker: LatLng, myLocation: LatLng?) {
        latestMarker = marker
        latestMyLocation = myLocation
        val readyMap = map ?: return
        if (styleDark != dark) {
            styleDark = dark
            style = null
            readyMap.setStyle(Style.Builder().fromUri(STYLE_URL)) { loaded ->
                if (styleDark != dark) return@setStyle
                style = loaded
                loaded.applyPalette(if (dark) MapPalette.Dark else MapPalette.Light)
                loaded.applyPoiIcons(context, dark)
                loaded.addSource(GeoJsonSource(MY_LOCATION_SOURCE_ID, latestMyLocation.toFeatures()))
                loaded.addLayer(
                    CircleLayer(MY_LOCATION_HALO_LAYER_ID, MY_LOCATION_SOURCE_ID).withProperties(
                        PropertyFactory.circleColor(MY_LOCATION_BLUE),
                        PropertyFactory.circleRadius(16f),
                        PropertyFactory.circleOpacity(0.18f),
                    )
                )
                loaded.addLayer(
                    CircleLayer(MY_LOCATION_DOT_LAYER_ID, MY_LOCATION_SOURCE_ID).withProperties(
                        PropertyFactory.circleColor(MY_LOCATION_BLUE),
                        PropertyFactory.circleRadius(7f),
                        PropertyFactory.circleStrokeColor(MARKER_STROKE),
                        PropertyFactory.circleStrokeWidth(2.5f),
                    )
                )
                loaded.addSource(GeoJsonSource(MARKER_SOURCE_ID, (latestMarker ?: marker).toFeature()))
                loaded.addLayer(
                    CircleLayer(MARKER_LAYER_ID, MARKER_SOURCE_ID).withProperties(
                        PropertyFactory.circleColor(MARKER_RED),
                        PropertyFactory.circleRadius(9f),
                        PropertyFactory.circleStrokeColor(MARKER_STROKE),
                        PropertyFactory.circleStrokeWidth(3f),
                    )
                )
            }
        } else {
            style?.getSourceAs<GeoJsonSource>(MARKER_SOURCE_ID)?.setGeoJson(marker.toFeature())
            style?.getSourceAs<GeoJsonSource>(MY_LOCATION_SOURCE_ID)?.setGeoJson(myLocation.toFeatures())
        }
    }
}

private fun LatLng.toMapLibre() = MapLibreLatLng(latitude, longitude)

private fun MapLibreLatLng.toApp() = LatLng(latitude, longitude)

private fun LatLng.toFeature() = Feature.fromGeometry(Point.fromLngLat(longitude, latitude))

/** One point, or an empty collection when the location is not known. */
private fun LatLng?.toFeatures() =
    FeatureCollection.fromFeatures(if (this == null) emptyList() else listOf(toFeature()))
