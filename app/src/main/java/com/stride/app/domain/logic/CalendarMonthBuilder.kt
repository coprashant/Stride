package com.stride.app.domain.logic

import com.stride.app.core.date.BsDateConverter
import com.stride.app.core.date.BsMonthData
import com.stride.app.domain.model.BsDate
import com.stride.app.domain.model.CalendarDay
import com.stride.app.domain.model.CalendarMode
import com.stride.app.domain.model.CalendarMonth
import com.stride.app.domain.model.DailySteps
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

class CalendarMonthBuilder @Inject constructor(
    private val converter: BsDateConverter
) {

    // Returns null when the month is outside the supported BS table range
    fun build(
        mode: CalendarMode,
        year: Int,
        month: Int,
        stepsByDate: Map<LocalDate, DailySteps>,
        today: LocalDate,
        defaultGoal: Int,
        firstDay: DayOfWeek = DayOfWeek.SUNDAY
    ): CalendarMonth? = when (mode) {
        CalendarMode.BS -> buildBs(year, month, stepsByDate, today, defaultGoal, firstDay)
        CalendarMode.AD -> buildAd(year, month, stepsByDate, today, defaultGoal, firstDay)
    }

    private fun buildBs(
        year: Int,
        month: Int,
        stepsByDate: Map<LocalDate, DailySteps>,
        today: LocalDate,
        defaultGoal: Int,
        firstDay: DayOfWeek
    ): CalendarMonth? {
        val lengths = BsMonthData.monthLengths[year] ?: return null
        if (month !in 1..12) return null
        val todayBs = converter.toBs(today) ?: return null

        val days = mutableListOf<CalendarDay>()
        for (day in 1..lengths[month - 1]) {
            val date = converter.toAd(BsDate(year, month, day)) ?: return null
            days += day(date, day, date.dayOfMonth, stepsByDate, today, defaultGoal)
        }

        val key = year * 100 + month
        return CalendarMonth(
            mode = CalendarMode.BS,
            year = year,
            month = month,
            leadingBlanks = StatsCalculator.daysSinceWeekStart(days.first().date, firstDay),
            days = days,
            hasPrevious = key > BsMonthData.FIRST_YEAR * 100 + 1,
            hasNext = key < todayBs.year * 100 + todayBs.month
        )
    }

    private fun buildAd(
        year: Int,
        month: Int,
        stepsByDate: Map<LocalDate, DailySteps>,
        today: LocalDate,
        defaultGoal: Int,
        firstDay: DayOfWeek
    ): CalendarMonth? {
        if (month !in 1..12) return null
        val yearMonth = YearMonth.of(year, month)

        val days = (1..yearMonth.lengthOfMonth()).map { dayNumber ->
            val date = yearMonth.atDay(dayNumber)
            day(date, dayNumber, converter.toBs(date)?.day, stepsByDate, today, defaultGoal)
        }
        return CalendarMonth(
            mode = CalendarMode.AD,
            year = year,
            month = month,
            leadingBlanks = StatsCalculator.daysSinceWeekStart(days.first().date, firstDay),
            days = days,
            hasPrevious = yearMonth.isAfter(YearMonth.from(BsMonthData.firstYearStartAd)),
            hasNext = yearMonth.isBefore(YearMonth.from(today))
        )
    }

    private fun day(
        date: LocalDate,
        day: Int,
        otherDay: Int?,
        stepsByDate: Map<LocalDate, DailySteps>,
        today: LocalDate,
        defaultGoal: Int
    ): CalendarDay {
        val row = stepsByDate[date]
        return CalendarDay(
            date = date,
            day = day,
            otherDay = otherDay,
            steps = row?.steps ?: 0,
            goal = row?.goal ?: defaultGoal,
            isToday = date == today,
            isFuture = date.isAfter(today)
        )
    }
}
