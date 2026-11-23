package com.stride.app.core.math

import com.stride.app.core.Constants
import com.stride.app.domain.model.ElevationSample
import com.stride.app.domain.model.RoutePoint
import com.stride.app.domain.model.Split
import kotlin.math.ceil
import kotlin.math.roundToLong

object SplitCalculator {
    private const val MIN_PARTIAL_SPLIT_METERS = 50.0

    // Builds equal distance splits from a route and the last split may be shorter
    fun calculate(points: List<RoutePoint>, splitMeters: Double): List<Split> {
        if (points.size < 2 || splitMeters <= 0.0) return emptyList()

        val splits = mutableListOf<Split>()
        var splitDistance = 0.0
        var splitTime = 0.0

        for (i in 1 until points.size) {
            val from = points[i - 1]
            val to = points[i]
            val elapsed = to.timestamp - from.timestamp
            if (elapsed <= 0L || RouteGap.isBreak(from, to)) continue
            // A rest has distance but its waiting time is not part of the pace
            val dt = if (elapsed > Constants.MAX_POINT_GAP_MILLIS) 0.0 else elapsed.toDouble()
            var remainingDistance = GeoMath.distanceMeters(
                from.latitude, from.longitude, to.latitude, to.longitude
            )
            if (remainingDistance <= 0.0) continue
            var remainingTime = dt

            while (splitDistance + remainingDistance >= splitMeters) {
                val needed = splitMeters - splitDistance
                val fraction = needed / remainingDistance
                val usedTime = remainingTime * fraction
                splits += Split(
                    index = splits.size + 1,
                    distanceMeters = splitMeters,
                    durationMillis = (splitTime + usedTime).roundToLong()
                )
                remainingDistance -= needed
                remainingTime -= usedTime
                splitDistance = 0.0
                splitTime = 0.0
            }
            splitDistance += remainingDistance
            splitTime += remainingTime
        }

        if (splitDistance >= MIN_PARTIAL_SPLIT_METERS) {
            splits += Split(
                index = splits.size + 1,
                distanceMeters = splitDistance,
                durationMillis = splitTime.roundToLong()
            )
        }
        return splits
    }

    // Altitude against distance and it is reduced to a small number of samples for drawing
    fun elevationProfile(points: List<RoutePoint>, maxSamples: Int = 200): List<ElevationSample> {
        val samples = mutableListOf<ElevationSample>()
        var distance = 0.0
        for (i in points.indices) {
            if (i > 0) {
                val from = points[i - 1]
                val to = points[i]
                val dt = to.timestamp - from.timestamp
                if (dt > 0L && !RouteGap.isBreak(from, to)) {
                    distance += GeoMath.distanceMeters(
                        from.latitude, from.longitude, to.latitude, to.longitude
                    )
                }
            }
            val altitude = points[i].altitude ?: continue
            samples += ElevationSample(distance, altitude)
        }
        if (samples.size <= maxSamples) return samples
        val step = ceil(samples.size / maxSamples.toDouble()).toInt()
        return samples.filterIndexed { index, _ -> index % step == 0 || index == samples.lastIndex }
    }
}
