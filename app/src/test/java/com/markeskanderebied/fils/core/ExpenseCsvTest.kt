package com.markeskanderebied.fils.core

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpenseCsvTest {

    private fun millisOf(year: Int, month: Int, day: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month, day, 12, 0, 0)
        }.timeInMillis

    private fun expense(
        title: String,
        amountMinor: Long,
        day: Int,
        category: Category = Category.FOOD,
        note: String = "",
        id: Long = 0L
    ) = Expense(
        id = id,
        title = title,
        amountMinor = amountMinor,
        category = category,
        dateMillis = millisOf(2026, Calendar.DECEMBER, day),
        note = note
    )

    @Test
    fun `an empty month is only the header`() {
        assertEquals("Date,Title,Category,Amount,Note\n", ExpenseCsv.build(emptyList()))
    }

    @Test
    fun `writes one line per expense, oldest first`() {
        val csv = ExpenseCsv.build(
            listOf(
                expense(title = "Taxi", amountMinor = 3_000L, day = 9, category = Category.TRANSPORT),
                expense(title = "Lunch", amountMinor = 12_500L, day = 3)
            )
        )

        assertEquals(
            "Date,Title,Category,Amount,Note\n" +
                "2026-12-03,Lunch,Food,125.00,\n" +
                "2026-12-09,Taxi,Transport,30.00,\n",
            csv
        )
    }

    @Test
    fun `quotes a field that contains a comma`() {
        val csv = ExpenseCsv.build(
            listOf(expense(title = "Lunch, coffee", amountMinor = 1_000L, day = 5))
        )

        assertTrue(csv.contains("\"Lunch, coffee\""))
    }

    @Test
    fun `doubles the quotes inside a field`() {
        val csv = ExpenseCsv.build(
            listOf(expense(title = "Say \"hi\"", amountMinor = 1_000L, day = 5))
        )

        assertTrue(csv.contains("\"Say \"\"hi\"\"\""))
    }

    @Test
    fun `quotes a note that runs over two lines`() {
        val csv = ExpenseCsv.build(
            listOf(
                expense(
                    title = "Lunch",
                    amountMinor = 1_000L,
                    day = 5,
                    note = "line one\nline two"
                )
            )
        )

        assertTrue(csv.contains("\"line one\nline two\""))
    }
}
