package com.stride.app.domain

import com.stride.app.core.date.BsDateConverter
import com.stride.app.domain.logic.CalendarMonthBuilder
import com.stride.app.domain.model.CalendarMode
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarMonthBuilderTest {

    private val builder = CalendarMonthBuilder(BsDateConverter())
    private val today = LocalDate.of(2026, 11, 15)

    @Test
    fun bsMonthHasCorrectLengthAndStartsOnItsAdDate() {
        val month = builder.build(CalendarMode.BS, 2083, 7, emptyMap(), today, 10_000)
        assertNotNull(month)
        assertEquals(30, month!!.days.size)
        assertEquals(LocalDate.of(2026, 10, 18), month.days.first().date)
        assertEquals(LocalDate.of(2026, 10, 18).dayOfWeek.value % 7, month.leadingBlanks)
    }

    @Test
    fun currentBsMonthCannotGoForward() {
        val month = builder.build(CalendarMode.BS, 2083, 7, emptyMap(), today, 10_000)!!
        assertFalse(month.hasNext)
        assertTrue(month.hasPrevious)
    }

    @Test
    fun adMonthMarksTodayAndFutureDays() {
        val month = builder.build(CalendarMode.AD, 2026, 11, emptyMap(), today, 10_000)!!
        assertEquals(30, month.days.size)
        assertTrue(month.days[14].isToday)
        assertTrue(month.days[15].isFuture)
        assertFalse(month.days[13].isFuture)
    }

    @Test
    fun unsupportedBsYearReturnsNull() {
        assertEquals(null, builder.build(CalendarMode.BS, 1999, 1, emptyMap(), today, 10_000))
    }

    @Test
    fun mondayStartShiftsLeadingBlanks() {
        // 1 November 2026 is a Sunday so a Monday first column needs six blanks
        val monday = builder.build(CalendarMode.AD, 2026, 11, emptyMap(), today, 10_000, DayOfWeek.MONDAY)!!
        val sunday = builder.build(CalendarMode.AD, 2026, 11, emptyMap(), today, 10_000, DayOfWeek.SUNDAY)!!
        assertEquals(6, monday.leadingBlanks)
        assertEquals(0, sunday.leadingBlanks)
    }
}
