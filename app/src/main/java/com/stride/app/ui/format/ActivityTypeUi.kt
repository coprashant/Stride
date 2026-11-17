package com.stride.app.ui.format

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Hiking
import androidx.compose.ui.graphics.vector.ImageVector
import com.stride.app.R
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import java.time.Instant
import java.time.ZoneId

@StringRes
fun ActivityType.labelRes(): Int = when (this) {
    ActivityType.WALK -> R.string.type_walk
    ActivityType.RUN -> R.string.type_run
    ActivityType.RIDE -> R.string.type_ride
    ActivityType.HIKE -> R.string.type_hike
}

fun ActivityType.icon(): ImageVector = when (this) {
    ActivityType.WALK -> Icons.AutoMirrored.Filled.DirectionsWalk
    ActivityType.RUN -> Icons.AutoMirrored.Filled.DirectionsRun
    ActivityType.RIDE -> Icons.AutoMirrored.Filled.DirectionsBike
    ActivityType.HIKE -> Icons.Filled.Hiking
}

// Uses the saved title or builds one such as Morning Run from the start time
fun Activity.displayTitle(context: Context): String {
    if (title.isNotBlank()) return title
    val hour = Instant.ofEpochMilli(startTime).atZone(ZoneId.systemDefault()).hour
    val part = when (hour) {
        in 5..11 -> R.string.part_morning
        in 12..16 -> R.string.part_afternoon
        in 17..20 -> R.string.part_evening
        else -> R.string.part_night
    }
    return context.getString(R.string.title_format, context.getString(part), context.getString(type.labelRes()))
}
