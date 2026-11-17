package com.stride.app.domain.model

import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

// Date in the Bikram Sambat calendar
data class BsDate(
    val year: Int,
    val month: Int,
    val day: Int
) {
    val monthName: String get() = MONTH_NAMES[month - 1]

    val isoText: String get() = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    val longText: String get() = "$day $monthName $year"

    // Month name and digits follow the given locale and Nepali uses Devanagari
    fun localizedLongText(locale: Locale): String {
        val format = NumberFormat.getIntegerInstance(locale).apply { isGroupingUsed = false }
        val name = if (locale.language == "ne") MONTH_NAMES_NE[month - 1] else monthName
        return "${format.format(day)} $name ${format.format(year)}"
    }

    companion object {
        val MONTH_NAMES_NE = listOf(
            "बैशाख", "जेठ", "असार", "श्रावण", "भदौ", "असोज",
            "कार्तिक", "मंसिर", "पौष", "माघ", "फाल्गुन", "चैत्र"
        )

        val MONTH_NAMES = listOf(
            "Baisakh", "Jestha", "Ashadh", "Shrawan", "Bhadra", "Ashwin",
            "Kartik", "Mangsir", "Poush", "Magh", "Falgun", "Chaitra"
        )
    }
}

// One day shown in both calendars
data class DualDate(
    val ad: LocalDate,
    val bs: BsDate?
) {
    val adText: String get() = ad.toString()

    val bsText: String get() = bs?.isoText.orEmpty()

    val bsLongText: String get() = bs?.longText.orEmpty()
}
