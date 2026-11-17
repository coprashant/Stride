package com.stride.app.ui.map

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.stride.app.R
import com.stride.app.domain.model.MapStyle
import com.stride.app.domain.model.RoutePoint
import com.stride.app.ui.format.LocalAppSettings
import com.stride.app.ui.format.LocalIsDark
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay

private val NEPAL_CENTER = GeoPoint(28.3949, 84.1240)
private const val NEPAL_ZOOM = 6.5
private const val LIVE_ZOOM = 17.0
private const val FIT_BORDER_PIXELS = 96
private const val TINY_SPAN_DEGREES = 0.0002

// Live mode follows the last point and fit mode zooms to show the whole route with start and finish dots
@SuppressLint("ClickableViewAccessibility")
@Composable
fun RouteMapView(
    points: List<RoutePoint>,
    modifier: Modifier = Modifier,
    fitRoute: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lineColor = MaterialTheme.colorScheme.primary.toArgb()
    val settings = LocalAppSettings.current
    val invertTiles = LocalIsDark.current && settings.darkMap
    val tileSource = if (settings.mapStyle == MapStyle.TOPOGRAPHIC) TileSourceFactory.OpenTopo else TileSourceFactory.MAPNIK

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            isTilesScaledToDpi = true
            minZoomLevel = 3.0
            maxZoomLevel = 19.0
            controller.setZoom(NEPAL_ZOOM)
            controller.setCenter(NEPAL_CENTER)
            // Keep map gestures from being stolen by the scrolling parent
            setOnTouchListener { view, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                        view.parent?.requestDisallowInterceptTouchEvent(true)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        view.parent?.requestDisallowInterceptTouchEvent(false)
                }
                false
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            if (view.tileProvider.tileSource.name() != tileSource.name()) view.setTileSource(tileSource)
            view.overlayManager.tilesOverlay.setColorFilter(if (invertTiles) TilesOverlay.INVERT_COLORS else null)
            renderRoute(view, points, lineColor, fitRoute)
        }
    )
}

private fun dot(color: Int): GradientDrawable = GradientDrawable().apply {
    shape = GradientDrawable.OVAL
    setColor(color)
    setStroke(4, Color.WHITE)
    setSize(36, 36)
}

private fun dotMarker(view: MapView, position: GeoPoint, color: Int): Marker = Marker(view).apply {
    this.position = position
    icon = dot(color)
    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
    setOnMarkerClickListener { _, _ -> true }
}

private fun renderRoute(view: MapView, points: List<RoutePoint>, lineColor: Int, fitRoute: Boolean) {
    view.overlays.clear()

    if (points.isEmpty()) {
        view.tag = 0
        view.invalidate()
        return
    }

    val geoPoints = points.map { GeoPoint(it.latitude, it.longitude) }

    if (geoPoints.size >= 2) {
        val line = Polyline(view).apply {
            setPoints(geoPoints)
            outlinePaint.color = lineColor
            outlinePaint.strokeWidth = 12f
        }
        view.overlays.add(line)
    }

    val last = geoPoints.last()
    if (fitRoute) {
        view.overlays.add(dotMarker(view, geoPoints.first(), Color.rgb(46, 160, 67)))
        view.overlays.add(dotMarker(view, last, Color.rgb(215, 58, 73)))
    } else {
        view.overlays.add(dotMarker(view, last, Color.rgb(33, 118, 255)))
    }

    val previousCount = view.tag as? Int ?: 0
    if (previousCount != geoPoints.size) {
        if (fitRoute) {
            val box = BoundingBox.fromGeoPoints(geoPoints)
            if (box.latitudeSpan < TINY_SPAN_DEGREES && box.longitudeSpan < TINY_SPAN_DEGREES) {
                view.controller.setZoom(LIVE_ZOOM)
                view.controller.setCenter(geoPoints.first())
            } else {
                view.zoomToBoundingBox(box, false, FIT_BORDER_PIXELS)
            }
        } else {
            if (previousCount == 0) view.controller.setZoom(LIVE_ZOOM)
            view.controller.animateTo(last)
        }
        view.tag = geoPoints.size
    }
    view.invalidate()
}

// Attribution text required by the map providers and it changes with the map style
@Composable
fun MapAttribution(modifier: Modifier = Modifier) {
    val style = LocalAppSettings.current.mapStyle
    Text(
        text = stringResource(
            if (style == MapStyle.TOPOGRAPHIC) R.string.map_attribution_topo else R.string.map_attribution
        ),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}
