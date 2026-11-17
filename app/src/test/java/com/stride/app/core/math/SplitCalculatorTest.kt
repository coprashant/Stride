package com.stride.app.core.math

import com.stride.app.domain.model.RoutePoint
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitCalculatorTest {

    // One degree of latitude is about 111 kilometers
    private fun straightRoute(totalMeters: Double, secondsPerStep: Long = 10, stepMeters: Double = 100.0): List<RoutePoint> {
        val metersPerDegree = 111_194.9
        val points = mutableListOf<RoutePoint>()
        var traveled = 0.0
        var time = 1_000_000L
        points += RoutePoint(27.0, 85.0, time)
        while (traveled < totalMeters) {
            traveled += stepMeters
            time += secondsPerStep * 1000
            points += RoutePoint(27.0 + traveled / metersPerDegree, 85.0, time)
        }
        return points
    }

    @Test
    fun fiveKilometerRouteGivesFiveFullSplits() {
        val splits = SplitCalculator.calculate(straightRoute(5000.0), 1000.0)
        assertEquals(5, splits.size)
        splits.forEach { assertEquals(1000.0, it.distanceMeters, 0.001) }
    }

    @Test
    fun evenPaceGivesEqualSplitTimes() {
        val splits = SplitCalculator.calculate(straightRoute(3000.0), 1000.0)
        // 100 meters every 10 seconds means 100 seconds per kilometer
        splits.forEach { assertTrue(abs(it.durationMillis - 100_000L) < 1_500L) }
    }

    @Test
    fun shortTailBecomesPartialSplit() {
        val splits = SplitCalculator.calculate(straightRoute(2500.0), 1000.0)
        assertEquals(3, splits.size)
        assertTrue(splits.last().distanceMeters in 400.0..600.0)
    }

    @Test
    fun tinyTailIsDropped() {
        val splits = SplitCalculator.calculate(straightRoute(1020.0, stepMeters = 10.0, secondsPerStep = 1), 1000.0)
        assertEquals(1, splits.size)
    }

    @Test
    fun emptyAndSinglePointGiveNoSplits() {
        assertTrue(SplitCalculator.calculate(emptyList(), 1000.0).isEmpty())
        assertTrue(SplitCalculator.calculate(listOf(RoutePoint(1.0, 1.0, 1L)), 1000.0).isEmpty())
    }

    @Test
    fun elevationProfileSkipsPointsWithoutAltitude() {
        val points = listOf(
            RoutePoint(27.0, 85.0, 0L, altitude = 100.0),
            RoutePoint(27.001, 85.0, 5_000L, altitude = null),
            RoutePoint(27.002, 85.0, 10_000L, altitude = 110.0)
        )
        val profile = SplitCalculator.elevationProfile(points)
        assertEquals(2, profile.size)
        assertTrue(profile.last().distanceMeters > 200.0)
    }
}
