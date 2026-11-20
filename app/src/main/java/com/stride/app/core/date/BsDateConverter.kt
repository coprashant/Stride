package com.stride.app.core.date

import com.stride.app.domain.model.BsDate
import com.stride.app.domain.model.DualDate
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BsDateConverter @Inject constructor() {

    // Returns null when the date is outside the supported table range
    fun toBs(ad: LocalDate): BsDate? {
        var remaining = ChronoUnit.DAYS.between(BsMonthData.firstYearStartAd, ad)
        if (remaining < 0) return null

        for (year in BsMonthData.FIRST_YEAR..BsMonthData.lastYear) {
            val months = BsMonthData.monthLengths[year] ?: return null
            val yearLength = months.sum()
            if (remaining >= yearLength) {
                remaining -= yearLength
                continue
            }
            var monthIndex = 0
            while (remaining >= months[monthIndex]) {
                remaining -= months[monthIndex]
                monthIndex++
            }
            return BsDate(year = year, month = monthIndex + 1, day = remaining.toInt() + 1)
        }
        return null
    }

    // Returns null when the BS date is invalid or outside the supported range
    fun toAd(bs: BsDate): LocalDate? {
        val months = BsMonthData.monthLengths[bs.year] ?: return null
        if (bs.month !in 1..12) return null
        if (bs.day !in 1..months[bs.month - 1]) return null

        var days = 0L
        for (year in BsMonthData.FIRST_YEAR until bs.year) {
            days += BsMonthData.monthLengths.getValue(year).sum()
        }
        for (index in 0 until bs.month - 1) {
            days += months[index]
        }
        days += bs.day - 1
        return BsMonthData.firstYearStartAd.plusDays(days)
    }

    fun toDualDate(ad: LocalDate): DualDate = DualDate(ad = ad, bs = toBs(ad))

    private val parsed = ConcurrentHashMap<String, DualDate>()

    // Saved rows repeat the same days so every date text is converted only once
    fun fromAdText(adText: String): DualDate {
        parsed[adText]?.let { return it }
        if (parsed.size >= MAX_CACHED_DATES) parsed.clear()
        return toDualDate(LocalDate.parse(adText)).also { parsed[adText] = it }
    }

    private companion object {
        const val MAX_CACHED_DATES = 8_192
    }
}
