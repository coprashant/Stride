package com.stride.app.domain.logic

import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.model.StreakInfo
import java.time.LocalDate
import kotlin.math.max

object StreakCalculator {

    // A day counts when its steps reached the goal stored for that day
    // The current streak stays alive when today is not finished but yesterday was
    fun calculate(history: List<DailySteps>, today: LocalDate): StreakInfo {
        val metDays: Set<LocalDate> = history
            .filter { it.goal > 0 && it.steps >= it.goal }
            .map { it.date.ad }
            .toSet()
        if (metDays.isEmpty()) return StreakInfo(0, 0)

        val sorted = metDays.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            run = if (sorted[i - 1].plusDays(1) == sorted[i]) run + 1 else 1
            best = max(best, run)
        }

        var cursor = if (today in metDays) today else today.minusDays(1)
        var current = 0
        while (cursor in metDays) {
            current++
            cursor = cursor.minusDays(1)
        }
        return StreakInfo(current = current, best = max(best, current))
    }
}
