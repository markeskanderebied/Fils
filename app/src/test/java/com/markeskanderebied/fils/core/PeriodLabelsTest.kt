package com.markeskanderebied.fils.core

import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class PeriodLabelsTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun millisOf(year: Int, month: Int, day: Int): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(year, month, day, 0, 0, 0)
        }.timeInMillis

    private fun dayAfter(year: Int, month: Int, day: Int): Long =
        millisOf(year, month, day) + 24L * 60L * 60L * 1000L

    @Test
    fun `a fortnight reads as two dates`() {
        assertEquals(
            "1 Dec - 14 Dec",
            PeriodLabels.format(
                millisOf(2026, Calendar.DECEMBER, 1),
                dayAfter(2026, Calendar.DECEMBER, 14),
                utc
            )
        )
    }

    @Test
    fun `a single day reads as the same date twice`() {
        assertEquals(
            "14 Dec - 14 Dec",
            PeriodLabels.format(
                millisOf(2026, Calendar.DECEMBER, 14),
                dayAfter(2026, Calendar.DECEMBER, 14),
                utc
            )
        )
    }

    @Test
    fun `a month reads as its name and year`() {
        assertEquals("December 2026", PeriodLabels.month(millisOf(2026, Calendar.DECEMBER, 14), utc))
    }

    @Test
    fun `a window across two years carries the year`() {
        assertEquals(
            "28 Dec 2026 - 3 Jan 2027",
            PeriodLabels.format(
                millisOf(2026, Calendar.DECEMBER, 28),
                dayAfter(2027, Calendar.JANUARY, 3),
                utc
            )
        )
    }
}
