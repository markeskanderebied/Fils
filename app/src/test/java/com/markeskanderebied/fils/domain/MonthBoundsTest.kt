package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.MonthBounds
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class MonthBoundsTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun millisOf(year: Int, month: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(year, month, day, hour, 0, 0)
        }.timeInMillis

    @Test
    fun `range starts on the first of the month at midnight`() {
        val range = MonthBounds.of(millisOf(2026, Calendar.MARCH, 15), utc)
        val start = Calendar.getInstance(utc).apply { timeInMillis = range.startMillis }
        assertEquals(2026, start.get(Calendar.YEAR))
        assertEquals(Calendar.MARCH, start.get(Calendar.MONTH))
        assertEquals(1, start.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, start.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, start.get(Calendar.MINUTE))
    }

    @Test
    fun `range ends at the start of the next month`() {
        val range = MonthBounds.of(millisOf(2026, Calendar.MARCH, 15), utc)
        val end = Calendar.getInstance(utc).apply { timeInMillis = range.endMillisExclusive }
        assertEquals(Calendar.APRIL, end.get(Calendar.MONTH))
        assertEquals(1, end.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, end.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun `february ends on the first of march`() {
        val range = MonthBounds.of(millisOf(2028, Calendar.FEBRUARY, 10), utc)
        val end = Calendar.getInstance(utc).apply { timeInMillis = range.endMillisExclusive }
        assertEquals(Calendar.MARCH, end.get(Calendar.MONTH))
        assertEquals(1, end.get(Calendar.DAY_OF_MONTH))
    }
}
