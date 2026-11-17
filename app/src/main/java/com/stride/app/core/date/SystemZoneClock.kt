package com.stride.app.core.date

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

// A clock that reads the current device timezone on every call
// The default system clock would keep the zone from the time it was created
class SystemZoneClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()

    override fun withZone(zone: ZoneId): Clock = system(zone)

    override fun instant(): Instant = Instant.now()
}
