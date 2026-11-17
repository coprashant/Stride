package com.stride.app.ui.format

import androidx.compose.runtime.staticCompositionLocalOf
import com.stride.app.domain.model.AppSettings
import com.stride.app.domain.model.CalendarMode

// Primary calendar after checking that BS dates are available
val LocalCalendarMode = staticCompositionLocalOf { CalendarMode.AD }

val LocalAppSettings = staticCompositionLocalOf { AppSettings() }

val LocalIsDark = staticCompositionLocalOf { false }
