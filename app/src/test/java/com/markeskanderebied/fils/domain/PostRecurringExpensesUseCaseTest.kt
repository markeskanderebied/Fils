package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.usecase.PostRecurringExpensesUseCase
import java.util.Calendar
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A monthly repeat posts on its day, once, and the newest one carries the flag. */
class PostRecurringExpensesUseCaseTest {

    private val repository = FakeExpenseRepository()
    private val post = PostRecurringExpensesUseCase(repository)

    private fun millisOf(year: Int, month: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month, day, hour, 0, 0)
        }.timeInMillis

    private suspend fun repeating(title: String, day: Int, month: Int = Calendar.DECEMBER): Long =
        repository.add(
            Expense(
                title = title,
                amountMinor = 45_000L,
                category = Category.BILLS,
                dateMillis = millisOf(2026, month, day),
                note = "rent",
                repeatMonthly = true
            )
        )

    @Test
    fun `a repeat posts on the day the next month comes round`() = runTest {
        repeating("Rent", day = 15)

        val posted = post(millisOf(2027, Calendar.JANUARY, 16))

        assertEquals(1, posted)
        val all = repository.allExpenses()
        assertEquals(2, all.size)
        assertEquals("Rent", all.last().title)
        assertEquals(millisOf(2027, Calendar.JANUARY, 15), all.last().dateMillis)
        assertEquals(45_000L, all.last().amountMinor)
    }

    @Test
    fun `nothing is posted before the day arrives`() = runTest {
        repeating("Rent", day = 15)

        assertEquals(0, post(millisOf(2027, Calendar.JANUARY, 14)))
        assertEquals(1, repository.allExpenses().size)
    }

    @Test
    fun `only the newest occurrence stays marked as repeating`() = runTest {
        repeating("Rent", day = 15)

        post(millisOf(2027, Calendar.JANUARY, 20))

        val all = repository.allExpenses()
        assertEquals(1, all.count { it.repeatMonthly })
        assertTrue(all.maxByOrNull { it.dateMillis }!!.repeatMonthly)
    }

    @Test
    fun `two missed months post both, oldest first`() = runTest {
        repeating("Rent", day = 15)

        val posted = post(millisOf(2027, Calendar.MARCH, 1))

        assertEquals(2, posted)
        val dates = repository.allExpenses().sortedBy { it.dateMillis }.map { it.dateMillis }
        assertEquals(
            listOf(
                millisOf(2026, Calendar.DECEMBER, 15),
                millisOf(2027, Calendar.JANUARY, 15),
                millisOf(2027, Calendar.FEBRUARY, 15)
            ),
            dates
        )
    }

    @Test
    fun `the 31st lands on the last day of a short month`() = runTest {
        repeating("Gym", day = 31)

        post(millisOf(2027, Calendar.FEBRUARY, 1))

        val newest = repository.allExpenses().maxByOrNull { it.dateMillis }!!
        assertEquals(millisOf(2027, Calendar.JANUARY, 31), newest.dateMillis)

        post(millisOf(2027, Calendar.MARCH, 1))
        val february = repository.allExpenses().maxByOrNull { it.dateMillis }!!
        assertEquals(millisOf(2027, Calendar.FEBRUARY, 28), february.dateMillis)
    }

    @Test
    fun `an expense that does not repeat is left alone`() = runTest {
        repository.add(
            Expense(
                title = "Coffee",
                amountMinor = 4_500L,
                category = Category.FOOD,
                dateMillis = millisOf(2026, Calendar.DECEMBER, 3),
                note = ""
            )
        )

        assertEquals(0, post(millisOf(2027, Calendar.JUNE, 1)))
        assertEquals(1, repository.allExpenses().size)
    }

    @Test
    fun `stopping a repeat means nothing more is posted`() = runTest {
        val id = repeating("Rent", day = 15)
        repository.setRepeating(id, false)

        assertEquals(0, post(millisOf(2027, Calendar.JUNE, 1)))
        assertEquals(1, repository.allExpenses().size)
    }
}
