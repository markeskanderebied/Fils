package com.markeskanderebied.fils.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * A short label for a half-open window: "1 Dec - 14 Dec", with the year added when
 * the window straddles two of them.
 */
object PeriodLabels {

    fun format(
        startMillis: Long,
        endMillisExclusive: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.getDefault()
    ): String {
        val first = Calendar.getInstance(timeZone).apply { timeInMillis = startMillis }
        val last = Calendar.getInstance(timeZone).apply { timeInMillis = endMillisExclusive - 1L }
        val pattern = if (first.get(Calendar.YEAR) == last.get(Calendar.YEAR)) {
            "d MMM"
        } else {
            "d MMM yyyy"
        }
        val format = SimpleDateFormat(pattern, locale).apply { this.timeZone = timeZone }
        return "${format.format(Date(first.timeInMillis))} - ${format.format(Date(last.timeInMillis))}"
    }

    /** The month a moment falls in, for the title above the list: "December 2026". */
    fun month(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.getDefault()
    ): String =
        SimpleDateFormat("MMMM yyyy", locale)
            .apply { this.timeZone = timeZone }
            .format(Date(epochMillis))
}
