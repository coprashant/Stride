package com.stride.app.core.gpx

import com.stride.app.core.Constants
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.RoutePoint
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Locale

// Writes a GPX track that Strava and other apps can import
object GpxWriter {

    fun write(activity: Activity, points: List<RoutePoint>, name: String): String {
        val out = StringBuilder()
        out.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        out.append("<gpx version=\"1.1\" creator=\"Stride\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n")
        out.append("  <metadata>\n")
        out.append("    <name>").append(escape(name)).append("</name>\n")
        out.append("    <time>").append(timeText(activity.startTime)).append("</time>\n")
        out.append("  </metadata>\n")
        out.append("  <trk>\n")
        out.append("    <name>").append(escape(name)).append("</name>\n")
        out.append("    <type>").append(typeText(activity.type)).append("</type>\n")

        var segmentOpen = false
        var previousTime = Long.MIN_VALUE
        for (point in points) {
            val gap = previousTime != Long.MIN_VALUE &&
                point.timestamp - previousTime > Constants.MAX_POINT_GAP_MILLIS
            if (!segmentOpen || gap) {
                if (segmentOpen) out.append("    </trkseg>\n")
                out.append("    <trkseg>\n")
                segmentOpen = true
            }
            out.append("      <trkpt lat=\"")
                .append(String.format(Locale.US, "%.6f", point.latitude))
                .append("\" lon=\"")
                .append(String.format(Locale.US, "%.6f", point.longitude))
                .append("\">")
            point.altitude?.let {
                out.append("<ele>").append(String.format(Locale.US, "%.1f", it)).append("</ele>")
            }
            out.append("<time>").append(timeText(point.timestamp)).append("</time>")
            out.append("</trkpt>\n")
            previousTime = point.timestamp
        }
        if (segmentOpen) out.append("    </trkseg>\n")

        out.append("  </trk>\n")
        out.append("</gpx>\n")
        return out.toString()
    }

    private fun typeText(type: ActivityType): String = when (type) {
        ActivityType.WALK -> "walking"
        ActivityType.RUN -> "running"
        ActivityType.RIDE -> "cycling"
        ActivityType.HIKE -> "hiking"
    }

    private fun timeText(millis: Long): String {
        return Instant.ofEpochMilli(millis).truncatedTo(ChronoUnit.SECONDS).toString()
    }

    private fun escape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
