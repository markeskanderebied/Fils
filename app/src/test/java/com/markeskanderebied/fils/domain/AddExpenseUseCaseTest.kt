package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.ExpenseDraft
import com.markeskanderebied.fils.domain.usecase.AddExpenseUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AddExpenseUseCaseTest {

    private val repository = FakeExpenseRepository()
    private val useCase = AddExpenseUseCase(repository)

    private fun draft(
        title: String = "Coffee",
        amountMinor: Long = 4_500L
    ) = ExpenseDraft(
        title = title,
        amountMinor = amountMinor,
        category = Category.FOOD,
        dateMillis = 1_000L
    )

    @Test
    fun `rejects a blank title`() = runTest {
        val result = useCase(draft(title = "   "))
        assertTrue(result.isFailure)
    }

    @Test
    fun `rejects a zero amount`() = runTest {
        val result = useCase(draft(amountMinor = 0L))
        assertTrue(result.isFailure)
    }

    @Test
    fun `rejects a negative amount`() = runTest {
        val result = useCase(draft(amountMinor = -500L))
        assertTrue(result.isFailure)
    }

    @Test
    fun `saves a valid draft with a trimmed title`() = runTest {
        val result = useCase(draft(title = "  Coffee  "))
        assertTrue(result.isSuccess)

        val saved = repository.observeExpenses(0L, Long.MAX_VALUE).first()
        assertEquals(1, saved.size)
        assertEquals("Coffee", saved.first().title)
        assertEquals(4_500L, saved.first().amountMinor)
    }
}
