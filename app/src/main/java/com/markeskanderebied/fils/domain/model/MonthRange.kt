package com.markeskanderebied.fils.domain.model

import java.util.Calendar
import java.util.TimeZone

/** Half-open window [startMillis, endMillisExclusive) covering one calendar month. */
data class MonthRange(val startMillis: Long, val endMillisExclusive: Long)

object MonthBounds {

    fun of(epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): MonthRange {
        val calendar = Calendar.getInstance(timeZone)
        calendar.timeInMillis = epochMillis
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val start = calendar.timeInMillis
        calendar.add(Calendar.MONTH, 1)
        return MonthRange(startMillis = start, endMillisExclusive = calendar.timeInMillis)
    }

    fun current(timeZone: TimeZone = TimeZone.getDefault()): MonthRange =
        of(System.currentTimeMillis(), timeZone)
}
