package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.core.ExpenseCsv
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.model.MonthBounds
import com.markeskanderebied.fils.domain.usecase.BuildMonthCsvUseCase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildMonthCsvUseCaseTest {

    private val repository = FakeExpenseRepository()
    private val useCase = BuildMonthCsvUseCase(repository)

    private fun expense(title: String, dateMillis: Long) = Expense(
        title = title,
        amountMinor = 12_500L,
        category = Category.FOOD,
        dateMillis = dateMillis
    )

    @Test
    fun `only the requested month reaches the file`() = runTest {
        val now = System.currentTimeMillis()
        repository.add(expense(title = "This month", dateMillis = now))
        repository.add(
            expense(title = "Long ago", dateMillis = now - 60L * 24L * 60L * 60L * 1000L)
        )

        val export = useCase()

        assertTrue(export.content.startsWith(ExpenseCsv.HEADER))
        assertTrue(export.content.contains("This month"))
        assertTrue(!export.content.contains("Long ago"))
    }

    @Test
    fun `the file is named after the month`() = runTest {
        val expected = SimpleDateFormat("yyyy-MM", Locale.US)
            .format(Date(MonthBounds.current().startMillis))

        assertEquals("fils-$expected.csv", useCase().fileName)
    }

    @Test
    fun `an empty month still gives a file with a header`() = runTest {
        assertEquals("${ExpenseCsv.HEADER}\n", useCase().content)
    }
}
