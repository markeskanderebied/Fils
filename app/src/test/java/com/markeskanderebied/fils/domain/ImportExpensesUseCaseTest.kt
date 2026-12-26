package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.core.ExpenseCsv
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.usecase.ImportExpensesUseCase
import java.util.Calendar
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Importing a file twice must not double the month. */
class ImportExpensesUseCaseTest {

    private val repository = FakeExpenseRepository()
    private val importExpenses = ImportExpensesUseCase(repository)

    private fun millisOf(day: Int, hour: Int = 12): Long =
        Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.DECEMBER, day, hour, 0, 0)
        }.timeInMillis

    private fun expense(
        title: String,
        amountMinor: Long = 4_500L,
        day: Int = 3,
        hour: Int = 12,
        category: Category = Category.FOOD,
        note: String = ""
    ) = Expense(
        title = title,
        amountMinor = amountMinor,
        category = category,
        dateMillis = millisOf(day, hour),
        note = note
    )

    @Test
    fun `a fresh file is added whole`() = runTest {
        val csv = ExpenseCsv.build(
            listOf(expense("Coffee"), expense("Train", category = Category.TRANSPORT, day = 4))
        )

        val summary = importExpenses(csv)

        assertEquals(2, summary.added)
        assertEquals(0, summary.duplicates)
        assertEquals(2, repository.allExpenses().size)
    }

    @Test
    fun `importing the same file twice adds nothing the second time`() = runTest {
        val csv = ExpenseCsv.build(listOf(expense("Coffee"), expense("Train", day = 4)))
        importExpenses(csv)

        val summary = importExpenses(csv)

        assertEquals(0, summary.added)
        assertEquals(2, summary.duplicates)
        assertEquals(2, repository.allExpenses().size)
    }

    @Test
    fun `a row already stored at another time of day is still a duplicate`() = runTest {
        repository.add(expense("Coffee", hour = 8))

        val summary = importExpenses(ExpenseCsv.build(listOf(expense("Coffee", hour = 21))))

        assertEquals(0, summary.added)
        assertEquals(1, summary.duplicates)
        assertEquals(1, repository.allExpenses().size)
    }

    @Test
    fun `a row repeated inside one file is added once`() = runTest {
        val csv = ExpenseCsv.build(listOf(expense("Coffee"), expense("Coffee")))

        val summary = importExpenses(csv)

        assertEquals(1, summary.added)
        assertEquals(1, summary.duplicates)
        assertEquals(1, repository.allExpenses().size)
    }

    @Test
    fun `the same title on another day is a different expense`() = runTest {
        repository.add(expense("Coffee", day = 3))

        val summary = importExpenses(ExpenseCsv.build(listOf(expense("Coffee", day = 4))))

        assertEquals(1, summary.added)
        assertEquals(2, repository.allExpenses().size)
    }

    @Test
    fun `rows it cannot read are reported and the rest still land`() = runTest {
        val csv = """
            Date,Title,Category,Amount,Note
            2026-12-03,Coffee,Food,45.00,
            not-a-date,Broken,Food,45.00,
        """.trimIndent()

        val summary = importExpenses(csv)

        assertEquals(1, summary.added)
        assertEquals(1, summary.unreadable)
        assertEquals(1, repository.allExpenses().size)
    }

    @Test
    fun `a file with nothing readable changes nothing`() = runTest {
        val summary = importExpenses("nonsense\nmore nonsense\n")

        assertEquals(0, summary.added)
        assertEquals(2, summary.unreadable)
        assertTrue(repository.allExpenses().isEmpty())
    }
}
