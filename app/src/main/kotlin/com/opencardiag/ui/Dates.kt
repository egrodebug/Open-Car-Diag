package com.opencardiag.ui

import android.icu.text.DateFormat
import android.icu.text.DateFormatSymbols
import android.icu.util.Calendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import java.util.Locale

/**
 * Date display in the app language. Persian uses the Solar Hijri (Jalali) calendar, which is what Iranians read;
 * dates are stored as epoch values and converted only here.
 */
object Dates {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun formatDateTime(
        epochMillis: Long,
        locale: Locale,
    ): String = DateFormat.getDateTimeInstance(DateFormat.LONG, DateFormat.SHORT, uLocale(locale)).format(epochMillis)

    /** [epochDay] is a calendar date (days since 1970-01-01), so it is formatted in UTC: no time-zone shift. */
    fun formatDay(
        epochDay: Long,
        locale: Locale,
        style: Int = DateFormat.MEDIUM,
    ): String =
        DateFormat
            .getDateInstance(style, uLocale(locale))
            .apply { timeZone = TimeZone.GMT_ZONE }
            .format(epochDay * MILLIS_PER_DAY)

    /** A calendar date split into the app calendar's year, month (0-based) and day. */
    data class Ymd(
        val year: Int,
        val month: Int,
        val day: Int,
    )

    private fun calendar(locale: Locale): Calendar =
        Calendar.getInstance(TimeZone.GMT_ZONE, uLocale(locale)).apply { clear() }

    fun split(
        epochDay: Long,
        locale: Locale,
    ): Ymd {
        val cal = calendar(locale).apply { timeInMillis = epochDay * MILLIS_PER_DAY }
        return Ymd(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
    }

    /** The epoch day of [date]; a day past the month's end is clamped to its last day. */
    fun join(
        date: Ymd,
        locale: Locale,
    ): Long {
        val cal = calendar(locale)
        cal.set(Calendar.YEAR, date.year)
        cal.set(Calendar.MONTH, date.month)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.DAY_OF_MONTH, date.day.coerceIn(1, cal.getActualMaximum(Calendar.DAY_OF_MONTH)))
        return Math.floorDiv(cal.timeInMillis, MILLIS_PER_DAY)
    }

    fun daysInMonth(
        year: Int,
        month: Int,
        locale: Locale,
    ): Int {
        val cal = calendar(locale)
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Month names of the app calendar (Farvardin… for Persian). */
    fun monthNames(locale: Locale): List<String> =
        DateFormatSymbols(calendar(locale), uLocale(locale))
            .getMonths(DateFormatSymbols.FORMAT, DateFormatSymbols.WIDE)
            .toList()

    /** Persian gets the Persian calendar; other languages keep their default (Gregorian). */
    fun uLocale(locale: Locale): ULocale {
        val base = ULocale.forLocale(locale)
        return if (locale.language == "fa") base.setKeywordValue("calendar", "persian") else base
    }
}
