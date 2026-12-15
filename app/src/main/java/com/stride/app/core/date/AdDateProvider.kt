package com.stride.app.core.date

import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Singleton
class AdDateProvider @Inject constructor(
    private val clock: Clock
) {
    private val refreshSignal = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    fun today(): LocalDate = LocalDate.now(clock)

    fun nowMillis(): Long = clock.millis()

    // Current device zone
    fun zone(): ZoneId = clock.zone

    // Call this when the system reports a date or timezone change
    fun refresh() {
        refreshSignal.tryEmit(Unit)
    }

    // Emits today and emits again whenever the date changes
    fun observeToday(): Flow<LocalDate> = channelFlow {
        launch {
            while (true) {
                send(today())
                delay(nextCheckDelayMillis())
            }
        }
        launch {
            refreshSignal.collect { send(today()) }
        }
    }.distinctUntilChanged()

    private fun nextCheckDelayMillis(): Long {
        val now = ZonedDateTime.now(clock)
        val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        val untilMidnight = Duration.between(now, nextMidnight).toMillis() + ONE_SECOND_MILLIS
        return untilMidnight.coerceIn(ONE_SECOND_MILLIS, MAX_CHECK_DELAY_MILLIS)
    }

    private companion object {
        const val ONE_SECOND_MILLIS = 1_000L
        const val MAX_CHECK_DELAY_MILLIS = 15L * 60L * 1000L
    }
}
