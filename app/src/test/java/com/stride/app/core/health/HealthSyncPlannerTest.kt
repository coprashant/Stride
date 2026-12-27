package com.stride.app.core.health

import com.stride.app.domain.model.RoutePoint
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthSyncPlannerTest {

    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2025, 3, 10)
    private val now = today.atStartOfDay(zone).toInstant().toEpochMilli() + 5_000

    @Test
    fun todayEndsNowAndFinishedDayEndsAtMidnightWithHigherVersion() {
        val open = HealthSyncPlanner.stepWindow(today, 100, today, now, zone)!!
        assertEquals(now, open.endMillis)
        assertEquals(200L, open.version)

        val yesterday = today.minusDays(1)
        val done = HealthSyncPlanner.stepWindow(yesterday, 100, today, now, zone)!!
        assertEquals(today.atStartOfDay(zone).toInstant().toEpochMilli(), done.endMillis)
        assertEquals(201L, done.version)
        assertEquals("stride-steps-2025-03-09", done.clientRecordId)
    }

    @Test
    fun futureDayAndEmptyWindowAreSkipped() {
        assertNull(HealthSyncPlanner.stepWindow(today.plusDays(1), 1, today, now, zone))
        val midnight = today.atStartOfDay(zone).toInstant().toEpochMilli()
        assertNull(HealthSyncPlanner.stepWindow(today, 1, today, midnight, zone))
    }

    @Test
    fun stepCountIgnoresZeroAndCapsLargeValues() {
        assertNull(HealthSyncPlanner.stepCount(0))
        assertEquals(500L, HealthSyncPlanner.stepCount(500))
        assertEquals(HealthSyncPlanner.MAX_STEPS_PER_RECORD, HealthSyncPlanner.stepCount(Int.MAX_VALUE))
    }

    private fun point(time: Long, lat: Double = 10.0, lng: Double = 20.0) = RoutePoint(lat, lng, time)

    @Test
    fun routeDropsOutOfRangeDuplicateAndInvalidPoints() {
        val result = HealthSyncPlanner.routePoints(
            listOf(point(30), point(10), point(10), point(5), point(20, lat = 95.0), point(40)),
            startMillis = 10,
            endMillis = 40
        )
        assertEquals(listOf(10L, 30L, 40L), result.map { it.timestamp })
    }

    @Test
    fun routeNeedsAtLeastTwoPoints() {
        assertTrue(HealthSyncPlanner.routePoints(listOf(point(10)), 0, 100).isEmpty())
    }

    @Test
    fun longRouteIsThinnedKeepingEnds() {
        val points = (0L until 10_000L).map { point(it) }
        val result = HealthSyncPlanner.routePoints(points, 0, 10_000)
        assertEquals(HealthSyncPlanner.MAX_ROUTE_POINTS, result.size)
        assertEquals(0L, result.first().timestamp)
        assertEquals(9_999L, result.last().timestamp)
    }

    @Test
    fun stateRoundTripsAndSkipsDamagedEntries() {
        val state = HealthSyncState(
            steps = mapOf("2025-03-10" to 201L),
            activities = mapOf(1234L to "-5:7")
        )
        assertEquals(state, HealthSyncState.decode(state.encode()))

        val damaged = HealthSyncState.decode("s,2025-03-10,x;junk;a,notanumber,1:1;s,2025-03-09,4")
        assertEquals(mapOf("2025-03-09" to 4L), damaged.steps)
        assertTrue(damaged.activities.isEmpty())
        assertNotNull(HealthSyncState.decode(null))
    }
}
