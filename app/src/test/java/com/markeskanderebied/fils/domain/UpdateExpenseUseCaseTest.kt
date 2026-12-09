package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.model.ExpenseDraft
import com.markeskanderebied.fils.domain.usecase.UpdateExpenseUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateExpenseUseCaseTest {

    private val repository = FakeExpenseRepository()
    private val useCase = UpdateExpenseUseCase(repository)

    private fun draft(
        title: String = "Coffee",
        amountMinor: Long = 4_500L,
        category: Category = Category.FOOD,
        dateMillis: Long = 1_000L
    ) = ExpenseDraft(
        title = title,
        amountMinor = amountMinor,
        category = category,
        dateMillis = dateMillis
    )

    private suspend fun seed(
        title: String = "Lunch",
        amountMinor: Long = 9_000L
    ): Long = repository.add(
        Expense(
            title = title,
            amountMinor = amountMinor,
            category = Category.FOOD,
            dateMillis = 500L
        )
    )

    @Test
    fun `rejects a blank title and keeps the stored expense`() = runTest {
        val id = seed()
        val result = useCase(id, draft(title = "   "))

        assertTrue(result.isFailure)
        assertEquals("Lunch", repository.observeExpenses(0L, Long.MAX_VALUE).first().single().title)
    }

    @Test
    fun `rejects a zero amount`() = runTest {
        val id = seed()
        assertTrue(useCase(id, draft(amountMinor = 0L)).isFailure)
    }

    @Test
    fun `rejects a negative amount`() = runTest {
        val id = seed()
        assertTrue(useCase(id, draft(amountMinor = -1L)).isFailure)
    }

    @Test
    fun `rewrites the stored expense and keeps its id`() = runTest {
        val id = seed()
        val result = useCase(
            id,
            draft(
                title = "  Dinner  ",
                amountMinor = 21_000L,
                category = Category.FOOD,
                dateMillis = 500L
            )
        )

        assertTrue(result.isSuccess)
        val stored = repository.observeExpenses(0L, Long.MAX_VALUE).first().single()
        assertEquals(id, stored.id)
        assertEquals("Dinner", stored.title)
        assertEquals(21_000L, stored.amountMinor)
        assertEquals(500L, stored.dateMillis)
    }

    @Test
    fun `editing one expense leaves the others untouched`() = runTest {
        val first = seed(title = "Lunch", amountMinor = 9_000L)
        val second = seed(title = "Taxi", amountMinor = 3_000L)

        useCase(second, draft(title = "Taxi home", amountMinor = 3_500L, dateMillis = 500L))

        val stored = repository.observeExpenses(0L, Long.MAX_VALUE).first()
        assertEquals(2, stored.size)
        val lunch = stored.first { it.id == first }
        val taxi = stored.first { it.id == second }
        assertEquals("Lunch", lunch.title)
        assertEquals(9_000L, lunch.amountMinor)
        assertEquals("Taxi home", taxi.title)
        assertEquals(3_500L, taxi.amountMinor)
    }
}
