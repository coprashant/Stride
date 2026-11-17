package com.stride.app.core.gpx

import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.DualDate
import com.stride.app.domain.model.RoutePoint
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GpxWriterTest {

    private val activity = Activity(
        id = 1, type = ActivityType.RUN, title = "", startTime = 1_700_000_000_000L,
        endTime = 1_700_000_600_000L, pausedAt = null, pausedTotalMillis = 0L,
        distanceMeters = 1000.0, movingTimeMillis = 600_000L, elevationGainMeters = 5.0,
        maxSpeedMps = 4.0, caloriesKcal = 80, date = DualDate(LocalDate.of(2023, 11, 14), null)
    )

    @Test
    fun writesTrackWithTypeNameAndPoints() {
        val points = listOf(
            RoutePoint(27.1, 85.2, 1_700_000_000_000L, altitude = 1300.5),
            RoutePoint(27.2, 85.3, 1_700_000_005_000L, altitude = 1301.0)
        )
        val xml = GpxWriter.write(activity, points, "Morning Run")
        assertTrue(xml.contains("<type>running</type>"))
        assertTrue(xml.contains("<name>Morning Run</name>"))
        assertTrue(xml.contains("lat=\"27.100000\" lon=\"85.200000\""))
        assertTrue(xml.contains("<ele>1300.5</ele>"))
        assertEquals(2, Regex("<trkpt ").findAll(xml).count())
    }

    @Test
    fun longGapStartsNewSegment() {
        val points = listOf(
            RoutePoint(27.1, 85.2, 1_700_000_000_000L),
            RoutePoint(27.2, 85.3, 1_700_000_300_000L)
        )
        val xml = GpxWriter.write(activity, points, "Run")
        assertEquals(2, Regex("<trkseg>").findAll(xml).count())
    }

    @Test
    fun escapesSpecialCharactersInName() {
        val xml = GpxWriter.write(activity, emptyList(), "Tom & Jerry <fast>")
        assertTrue(xml.contains("Tom &amp; Jerry &lt;fast&gt;"))
    }
}
