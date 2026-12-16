package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.usecase.RestoreExpenseUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RestoreExpenseUseCaseTest {

    private val repository = FakeExpenseRepository()
    private val restore = RestoreExpenseUseCase(repository)

    private suspend fun all() = repository.observeExpenses(0L, Long.MAX_VALUE).first()

    @Test
    fun `brings the row back with its id and its values`() = runTest {
        val id = repository.add(
            Expense(
                title = "Lunch",
                amountMinor = 12_500L,
                category = Category.FOOD,
                dateMillis = 1_000L,
                note = "with Sara"
            )
        )
        val stored = all().single()
        repository.delete(id)
        assertTrue(all().isEmpty())

        val result = restore(stored)

        assertTrue(result.isSuccess)
        val back = all().single()
        assertEquals(id, back.id)
        assertEquals("Lunch", back.title)
        assertEquals(12_500L, back.amountMinor)
        assertEquals("with Sara", back.note)
        assertEquals(1_000L, back.dateMillis)
    }
}
