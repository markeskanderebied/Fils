package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.MonthlyBudget
import com.markeskanderebied.fils.domain.usecase.ClearBudgetUseCase
import com.markeskanderebied.fils.domain.usecase.SetBudgetUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SetBudgetUseCaseTest {

    private val repository = FakeBudgetRepository()
    private val setBudget = SetBudgetUseCase(repository)
    private val clearBudget = ClearBudgetUseCase(repository)

    @Test
    fun `rejects a zero budget`() = runTest {
        val result = setBudget(MonthlyBudget(Category.FOOD, 0L))

        assertTrue(result.isFailure)
        assertTrue(repository.observeBudgets().first().isEmpty())
    }

    @Test
    fun `rejects a negative budget`() = runTest {
        assertTrue(setBudget(MonthlyBudget(Category.FOOD, -100L)).isFailure)
    }

    @Test
    fun `saves a budget for a category`() = runTest {
        assertTrue(setBudget(MonthlyBudget(Category.TRANSPORT, 80_000L)).isSuccess)

        val stored = repository.observeBudgets().first().single()
        assertEquals(Category.TRANSPORT, stored.category)
        assertEquals(80_000L, stored.amountMinor)
    }

    @Test
    fun `setting the same category again replaces its budget`() = runTest {
        setBudget(MonthlyBudget(Category.FOOD, 50_000L))
        setBudget(MonthlyBudget(Category.FOOD, 70_000L))

        val stored = repository.observeBudgets().first()
        assertEquals(1, stored.size)
        assertEquals(70_000L, stored.single().amountMinor)
    }

    @Test
    fun `clearing removes only that category`() = runTest {
        setBudget(MonthlyBudget(Category.FOOD, 50_000L))
        setBudget(MonthlyBudget(Category.BILLS, 90_000L))

        assertTrue(clearBudget(Category.FOOD).isSuccess)

        val stored = repository.observeBudgets().first()
        assertEquals(1, stored.size)
        assertEquals(Category.BILLS, stored.single().category)
    }
}
