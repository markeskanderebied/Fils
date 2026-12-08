package com.markeskanderebied.fils.data

import com.markeskanderebied.fils.data.local.DemoExpenses
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.MonthBounds
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoExpensesTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun millisOf(year: Int, month: Int, day: Int, hour: Int): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(year, month, day, hour, 0, 0)
        }.timeInMillis

    @Test
    fun `seeds a few usable expenses`() {
        val rows = DemoExpenses.forMonthOf(millisOf(2026, Calendar.MARCH, 15, 10), utc)

        assertTrue(rows.size >= 3)
        rows.forEach { row ->
            assertTrue(row.title.isNotBlank())
            assertTrue(row.amountMinor > 0L)
            assertTrue(Category.entries.any { it.name == row.category })
        }
    }

    @Test
    fun `every seeded expense is inside the month and never in the future`() {
        val now = millisOf(2026, Calendar.MARCH, 15, 10)
        val range = MonthBounds.of(now, utc)

        DemoExpenses.forMonthOf(now, utc).forEach { row ->
            assertTrue(row.dateMillis >= range.startMillis)
            assertTrue(row.dateMillis < range.endMillisExclusive)
            assertTrue(row.dateMillis <= now)
        }
    }

    @Test
    fun `on the first of the month everything still lands on that day`() {
        val now = millisOf(2026, Calendar.APRIL, 1, 7)
        val start = MonthBounds.of(now, utc).startMillis
        val endOfDay = start + 24L * 60L * 60L * 1000L

        DemoExpenses.forMonthOf(now, utc).forEach { row ->
            assertTrue(row.dateMillis >= start)
            assertTrue(row.dateMillis < endOfDay)
        }
    }

    @Test
    fun `a short month keeps every seeded expense inside it`() {
        val now = millisOf(2027, Calendar.FEBRUARY, 28, 22)
        val range = MonthBounds.of(now, utc)

        DemoExpenses.forMonthOf(now, utc).forEach { row ->
            assertTrue(row.dateMillis >= range.startMillis)
            assertTrue(row.dateMillis < range.endMillisExclusive)
        }
    }
}
