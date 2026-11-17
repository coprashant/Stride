package com.stride.app.core.date

import java.time.LocalDate

// Month lengths for Bikram Sambat years
// Baisakh 1 of year 2080 BS falls on 14 April 2023 AD
// Verify every row against an official Nepali calendar before release
// Years from 2084 onward are best effort values and need extra checking
object BsMonthData {
    const val FIRST_YEAR = 2080

    val firstYearStartAd: LocalDate = LocalDate.of(2023, 4, 14)

    val monthLengths: Map<Int, IntArray> = mapOf(
        2080 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2081 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 30, 29, 30, 30, 30),
        2082 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2083 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2084 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2085 to intArrayOf(31, 32, 31, 32, 30, 31, 30, 30, 29, 30, 30, 30),
        2086 to intArrayOf(30, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 30),
        2087 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 30, 29, 30, 30, 30),
        2088 to intArrayOf(30, 31, 32, 32, 30, 31, 30, 30, 29, 30, 30, 30),
        2089 to intArrayOf(30, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 30),
        2090 to intArrayOf(30, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 30)
    )

    val lastYear: Int = monthLengths.keys.max()
}
