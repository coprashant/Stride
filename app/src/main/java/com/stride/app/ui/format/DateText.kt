package com.stride.app.ui.format

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.stride.app.R
import com.stride.app.domain.model.CalendarMode
import com.stride.app.domain.model.DualDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

// Helpers that show the date in the primary calendar first and the other one second

private fun DualDate.adFull(locale: Locale): String =
    ad.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale))

private fun DualDate.adMedium(locale: Locale): String =
    ad.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))

private fun DualDate.adLong(locale: Locale): String =
    ad.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))

private fun DualDate.bsLong(locale: Locale): String? = bs?.localizedLongText(locale)

fun DualDate.primaryFull(mode: CalendarMode, locale: Locale): String =
    if (mode == CalendarMode.BS) bsLong(locale) ?: adFull(locale) else adFull(locale)

// Day month and year without the weekday
fun DualDate.primaryLong(mode: CalendarMode, locale: Locale): String =
    if (mode == CalendarMode.BS) bsLong(locale) ?: adLong(locale) else adLong(locale)

fun DualDate.secondaryFull(mode: CalendarMode, locale: Locale): String? =
    if (mode == CalendarMode.BS) adFull(locale) else bsLong(locale)

fun DualDate.primaryMedium(mode: CalendarMode, locale: Locale): String =
    if (mode == CalendarMode.BS) bsLong(locale) ?: adMedium(locale) else adMedium(locale)

fun DualDate.secondaryMedium(mode: CalendarMode, locale: Locale): String? =
    if (mode == CalendarMode.BS) adMedium(locale) else bsLong(locale)

// Numeric day of month in the primary and secondary calendar
fun DualDate.primaryDay(mode: CalendarMode): Int =
    if (mode == CalendarMode.BS) bs?.day ?: ad.dayOfMonth else ad.dayOfMonth

fun DualDate.secondaryDay(mode: CalendarMode): Int? =
    if (mode == CalendarMode.BS) ad.dayOfMonth else bs?.day

@Composable
fun calendarLabel(mode: CalendarMode): String =
    stringResource(if (mode == CalendarMode.BS) R.string.date_bs else R.string.date_ad)

fun CalendarMode.other(): CalendarMode = if (this == CalendarMode.BS) CalendarMode.AD else CalendarMode.BS
