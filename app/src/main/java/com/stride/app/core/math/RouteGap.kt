package com.stride.app.core.math

import com.stride.app.core.Constants
import com.stride.app.domain.model.RoutePoint

// One rule for "is there a hole in the route here" shared by recording, the map,
// the share card, GPX export and splits so they all agree
object RouteGap {

    // A break needs a long silence and a real jump. A long silence alone is just a rest,
    // because location updates stop while the person stands still
    fun isBreak(elapsedMillis: Long, jumpMeters: Double): Boolean =
        elapsedMillis > Constants.MAX_POINT_GAP_MILLIS && jumpMeters > Constants.REST_DRIFT_METERS

    fun isBreak(from: RoutePoint, to: RoutePoint): Boolean {
        val elapsed = to.timestamp - from.timestamp
        if (elapsed <= Constants.MAX_POINT_GAP_MILLIS) return false
        val jump = GeoMath.distanceMeters(from.latitude, from.longitude, to.latitude, to.longitude)
        return isBreak(elapsed, jump)
    }

    // Splits a route into unbroken pieces so a line is never drawn across a hole
    fun segments(points: List<RoutePoint>): List<List<RoutePoint>> {
        if (points.isEmpty()) return emptyList()
        val result = ArrayList<List<RoutePoint>>()
        var current = ArrayList<RoutePoint>()
        var previous: RoutePoint? = null
        for (point in points) {
            val last = previous
            if (last != null && isBreak(last, point)) {
                result += current
                current = ArrayList()
            }
            current += point
            previous = point
        }
        result += current
        return result
    }
}
