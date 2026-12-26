package com.markeskanderebied.fils.core

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reading back what [ExpenseCsv.build] writes, and refusing what it cannot place. */
class ExpenseCsvParseTest {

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
        note: String = ""
    ) = Expense(
        title = title,
        amountMinor = amountMinor,
        category = category,
        dateMillis = millisOf(2026, Calendar.DECEMBER, day),
        note = note
    )

    @Test
    fun `a written file reads back as the same expenses`() {
        val original = listOf(
            expense("Coffee", 4_500L, 3),
            expense("Train", 12_000L, 4, category = Category.TRANSPORT, note = "to the coast"),
            expense("Lunch", 8_750L, 5, category = Category.FOOD, note = "with Sam, split")
        )

        val parsed = ExpenseCsv.parse(ExpenseCsv.build(original))

        assertEquals(0, parsed.unreadable)
        assertEquals(3, parsed.expenses.size)
        assertEquals(original.map { it.title }, parsed.expenses.map { it.title })
        assertEquals(original.map { it.amountMinor }, parsed.expenses.map { it.amountMinor })
        assertEquals(original.map { it.category }, parsed.expenses.map { it.category })
        assertEquals(original.map { it.note }, parsed.expenses.map { it.note })
        assertEquals(original.map { it.dateMillis }, parsed.expenses.map { it.dateMillis })
    }

    @Test
    fun `a note with a comma or a quote survives the trip`() {
        val original = listOf(expense("Book", 3_000L, 7, note = "said \"buy two, maybe three\""))

        val parsed = ExpenseCsv.parse(ExpenseCsv.build(original))

        assertEquals(0, parsed.unreadable)
        assertEquals("said \"buy two, maybe three\"", parsed.expenses.single().note)
    }

    @Test
    fun `a file without the header is still read`() {
        val parsed = ExpenseCsv.parse("2026-12-03,Coffee,Food,45.00,\n")

        assertEquals(0, parsed.unreadable)
        assertEquals("Coffee", parsed.expenses.single().title)
        assertEquals(4_500L, parsed.expenses.single().amountMinor)
    }

    @Test
    fun `rows it cannot place are counted, not guessed`() {
        val csv = """
            Date,Title,Category,Amount,Note
            2026-13-45,Broken date,Food,45.00,
            2026-12-03,Coffee,Snacks,45.00,
            2026-12-03,Coffee,Food,
            2026-12-03,Coffee,Food,0.00,
            2026-12-04,Real row,Food,45.00,
        """.trimIndent()

        val parsed = ExpenseCsv.parse(csv)

        assertEquals(4, parsed.unreadable)
        assertEquals(1, parsed.expenses.size)
        assertEquals("Real row", parsed.expenses.single().title)
    }

    @Test
    fun `a category written as its storage name is read too`() {
        val parsed = ExpenseCsv.parse("2026-12-03,Bus,TRANSPORT,20.00,\n")

        assertEquals(Category.TRANSPORT, parsed.expenses.single().category)
    }

    @Test
    fun `an empty file is nothing at all`() {
        val parsed = ExpenseCsv.parse("")

        assertTrue(parsed.expenses.isEmpty())
        assertEquals(0, parsed.unreadable)
    }
}
