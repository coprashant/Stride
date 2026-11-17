package com.stride.app.core.date

import com.stride.app.domain.model.BsDate
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BsDateConverterTest {

    private val converter = BsDateConverter()

    @Test
    fun startOfTableMapsToFirstBaisakh2080() {
        assertEquals(BsDate(2080, 1, 1), converter.toBs(LocalDate.of(2023, 4, 14)))
    }

    @Test
    fun newYear2083MapsToApril14() {
        assertEquals(BsDate(2083, 1, 1), converter.toBs(LocalDate.of(2026, 4, 14)))
    }

    @Test
    fun midNovember2026MapsToKartik2083() {
        val bs = converter.toBs(LocalDate.of(2026, 11, 15))
        assertEquals(BsDate(2083, 7, 29), bs)
        assertEquals("2083-07-29", bs?.isoText)
        assertEquals("29 Kartik 2083", bs?.longText)
    }

    @Test
    fun dateBeforeTableReturnsNull() {
        assertNull(converter.toBs(LocalDate.of(2023, 4, 13)))
    }

    @Test
    fun dateAfterTableReturnsNull() {
        assertNull(converter.toBs(LocalDate.of(2100, 1, 1)))
    }

    @Test
    fun roundTripWorksForEveryDayInRange() {
        var date = LocalDate.of(2023, 4, 14)
        val end = LocalDate.of(2030, 12, 31)
        while (!date.isAfter(end)) {
            val bs = converter.toBs(date)
            assertNotNull(bs)
            assertEquals(date, converter.toAd(bs!!))
            date = date.plusDays(1)
        }
    }

    @Test
    fun invalidBsDayReturnsNull() {
        assertNull(converter.toAd(BsDate(2083, 1, 32)))
    }
}
