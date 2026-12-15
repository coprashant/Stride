package com.stride.app.ui.map

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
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
import androidx.core.view.doOnLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.stride.app.R
import com.stride.app.domain.model.MapStyle
import com.stride.app.domain.model.RoutePoint
import com.stride.app.ui.format.LocalAppSettings
import com.stride.app.ui.format.LocalIsDark
import com.stride.app.core.math.RouteGap
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay

private val NEPAL_CENTER = GeoPoint(28.3949, 84.1240)
private const val NEPAL_ZOOM = 6.5
private const val LIVE_ZOOM = 17.0
private const val FIT_BORDER_PIXELS = 96
private const val TINY_SPAN_DEGREES = 0.0002
// The live map stops following the runner for a while after the user moves it
private const val PAN_PAUSE_MILLIS = 8_000L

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

    val touchClock = remember { TouchClock() }
    val mapView = remember {
        // Tile cache config must run before creating the first MapView
        MapConfig.ensure(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            isTilesScaledToDpi = true
            minZoomLevel = 3.0
            maxZoomLevel = 19.0
            controller.setZoom(NEPAL_ZOOM)
            controller.setCenter(NEPAL_CENTER)
            setOnTouchListener { view, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                        touchClock.at = SystemClock.uptimeMillis()
                        view.parent?.requestDisallowInterceptTouchEvent(true)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        view.parent?.requestDisallowInterceptTouchEvent(false)
                }
                false
            }
        }
    }
    // Remembers what was drawn last so a recomposition with the same route costs nothing
    val drawn = remember { DrawnRoute() }
    val tileSource = if (settings.mapStyle == MapStyle.TOPOGRAPHIC) TileSourceFactory.OpenTopo else TileSourceFactory.MAPNIK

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
            val invertChanged = drawn.inverted != invertTiles
            if (invertChanged) {
                view.overlayManager.tilesOverlay.setColorFilter(if (invertTiles) TilesOverlay.INVERT_COLORS else null)
                drawn.inverted = invertTiles
            }
            if (invertChanged || drawn.points !== points || drawn.lineColor != lineColor || drawn.fitRoute != fitRoute) {
                val recenter = SystemClock.uptimeMillis() - touchClock.at > PAN_PAUSE_MILLIS
                renderRoute(view, points, lineColor, fitRoute, recenter, invertTiles)
                drawn.points = points
                drawn.lineColor = lineColor
                drawn.fitRoute = fitRoute
            }
        }
    )
}

private class TouchClock {
    var at: Long = 0L
}

private class DrawnRoute {
    var points: List<RoutePoint>? = null
    var lineColor: Int = 0
    var fitRoute: Boolean = false
    var inverted: Boolean? = null
}

private fun dot(color: Int): GradientDrawable = GradientDrawable().apply {
    shape = GradientDrawable.OVAL
    setColor(color)
    setStroke(5, Color.WHITE)
    setSize(38, 38)
}

private fun dotMarker(view: MapView, position: GeoPoint, color: Int): Marker = Marker(view).apply {
    this.position = position
    icon = dot(color)
    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
    setOnMarkerClickListener { _, _ -> true }
}

// The map data licence asks for a visible credit and the tile source supplies the text
private fun addAttribution(view: MapView, lightText: Boolean) {
    view.overlays.add(
        CopyrightOverlay(view.context).apply {
            setTextColor(if (lightText) Color.WHITE else Color.DKGRAY)
        }
    )
}

private fun renderRoute(
    view: MapView,
    points: List<RoutePoint>,
    lineColor: Int,
    fitRoute: Boolean,
    recenter: Boolean,
    lightText: Boolean
) {
    view.overlays.clear()

    if (points.isEmpty()) {
        addAttribution(view, lightText)
        view.tag = 0
        view.invalidate()
        return
    }

    val geoPoints = points.map { GeoPoint(it.latitude, it.longitude) }

    // One line per unbroken stretch so a lost signal never draws a straight jump across the map
    RouteGap.segments(points).forEach { segment ->
        if (segment.size >= 2) {
            val line = Polyline(view).apply {
                setPoints(segment.map { GeoPoint(it.latitude, it.longitude) })
                outlinePaint.color = lineColor
                outlinePaint.strokeWidth = 13f
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.strokeJoin = Paint.Join.ROUND
            }
            view.overlays.add(line)
        }
    }

    val last = geoPoints.last()
    if (fitRoute) {
        view.overlays.add(dotMarker(view, geoPoints.first(), Color.rgb(46, 160, 67)))
        view.overlays.add(dotMarker(view, last, Color.rgb(215, 58, 73)))
    } else {
        view.overlays.add(dotMarker(view, last, Color.rgb(33, 118, 255)))
    }

    addAttribution(view, lightText)

    val previousCount = view.tag as? Int ?: 0
    if (previousCount != geoPoints.size) {
        if (fitRoute) {
            val box = BoundingBox.fromGeoPoints(geoPoints)
            if (box.latitudeSpan < TINY_SPAN_DEGREES && box.longitudeSpan < TINY_SPAN_DEGREES) {
                view.controller.setZoom(LIVE_ZOOM)
                view.controller.setCenter(geoPoints.first())
            } else {
                // Defer bounding fit until MapView has non-zero layout dimensions
                view.doOnLayout { fitToBox(view, box) }
            }
        } else {
            if (previousCount == 0) view.controller.setZoom(LIVE_ZOOM)
            if (previousCount == 0 || recenter) view.controller.animateTo(last)
        }
        view.tag = geoPoints.size
    }
    view.invalidate()
}

private fun fitToBox(view: MapView, box: BoundingBox) {
    val minSide = minOf(view.width, view.height)
    if (minSide <= 0) return
    val border = minOf(FIT_BORDER_PIXELS, minSide / 4)
    view.zoomToBoundingBox(box, false, border)
}
