package com.markeskanderebied.fils.ui

import com.markeskanderebied.fils.domain.FakeExpenseRepository
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.model.ExpenseDraft
import com.markeskanderebied.fils.domain.usecase.AddExpenseUseCase
import com.markeskanderebied.fils.domain.usecase.DeleteExpenseUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveExpensesUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveMonthlyTotalUseCase
import com.markeskanderebied.fils.domain.usecase.UpdateExpenseUseCase
import com.markeskanderebied.fils.ui.expenses.ExpenseListViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeExpenseRepository()

    private fun buildViewModel() = ExpenseListViewModel(
        observeExpenses = ObserveExpensesUseCase(repository),
        observeMonthlyTotal = ObserveMonthlyTotalUseCase(repository),
        addExpenseUseCase = AddExpenseUseCase(repository),
        updateExpenseUseCase = UpdateExpenseUseCase(repository),
        deleteExpenseUseCase = DeleteExpenseUseCase(repository)
    )

    private fun draft(
        title: String,
        amountMinor: Long,
        category: Category = Category.FOOD
    ) = ExpenseDraft(
        title = title,
        amountMinor = amountMinor,
        category = category,
        dateMillis = System.currentTimeMillis()
    )

    @Test
    fun `starts with an empty list and a zero total`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.expenses.isEmpty())
        assertEquals("0.00 EGP", state.summaryTotalFormatted)
        assertEquals("Spent this month", state.summaryLabel)
        assertTrue(!state.isLoading)
        collector.cancel()
    }

    @Test
    fun `adding an expense updates the list and the month total`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.expenses.size)
        assertEquals("125.00 EGP", state.summaryTotalFormatted)
        assertEquals(1, state.summaryExpenseCount)
        collector.cancel()
    }

    @Test
    fun `editing an expense rewrites it and the total follows`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L))
        advanceUntilIdle()
        val saved = viewModel.uiState.value.expenses.single()

        viewModel.update(saved, draft(title = "Lunch with Sara", amountMinor = 20_000L))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.expenses.size)
        assertEquals(saved.id, state.expenses.single().id)
        assertEquals("Lunch with Sara", state.expenses.single().title)
        assertEquals("200.00 EGP", state.summaryTotalFormatted)
        assertNull(state.error)
        collector.cancel()
    }

    @Test
    fun `an invalid edit surfaces an error and keeps the old values`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L))
        advanceUntilIdle()
        val saved = viewModel.uiState.value.expenses.single()

        viewModel.update(saved, draft(title = "  ", amountMinor = 0L))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.error != null)
        assertEquals("Lunch", state.expenses.single().title)
        assertEquals("125.00 EGP", state.summaryTotalFormatted)
        collector.cancel()
    }

    @Test
    fun `deleting an expense removes it and drops the total`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L))
        advanceUntilIdle()
        val saved = viewModel.uiState.value.expenses.single()

        viewModel.delete(saved)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.expenses.isEmpty())
        assertEquals("0.00 EGP", state.summaryTotalFormatted)
        collector.cancel()
    }

    @Test
    fun `a rejected expense surfaces an error`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "  ", amountMinor = 0L))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.error != null)
        assertTrue(viewModel.uiState.value.expenses.isEmpty())
        collector.cancel()
    }

    @Test
    fun `filtering by category narrows the list and the summary`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L, category = Category.FOOD))
        viewModel.add(draft(title = "Taxi", amountMinor = 3_000L, category = Category.TRANSPORT))
        advanceUntilIdle()

        viewModel.selectCategory(Category.TRANSPORT)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(Category.TRANSPORT, state.selectedCategory)
        assertEquals("Taxi", state.expenses.single().title)
        assertEquals("Transport this month", state.summaryLabel)
        assertEquals("30.00 EGP", state.summaryTotalFormatted)
        assertEquals(1, state.summaryExpenseCount)
        collector.cancel()
    }

    @Test
    fun `clearing the filter brings the whole month back`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L, category = Category.FOOD))
        viewModel.add(draft(title = "Taxi", amountMinor = 3_000L, category = Category.TRANSPORT))
        advanceUntilIdle()

        viewModel.selectCategory(Category.TRANSPORT)
        advanceUntilIdle()
        viewModel.selectCategory(null)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.selectedCategory)
        assertEquals(2, state.expenses.size)
        assertEquals("Spent this month", state.summaryLabel)
        assertEquals("155.00 EGP", state.summaryTotalFormatted)
        collector.cancel()
    }

    @Test
    fun `a category with nothing in it shows an empty list and a zero summary`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L, category = Category.FOOD))
        advanceUntilIdle()

        viewModel.selectCategory(Category.HEALTH)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.expenses.isEmpty())
        assertEquals("Health this month", state.summaryLabel)
        assertEquals("0.00 EGP", state.summaryTotalFormatted)
        assertEquals(0, state.summaryExpenseCount)
        collector.cancel()
    }

    @Test
    fun `an expense outside the current month is not on the screen`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        repository.add(
            Expense(
                title = "Last month",
                amountMinor = 50_000L,
                category = Category.FOOD,
                dateMillis = System.currentTimeMillis() - 40L * 24L * 60L * 60L * 1000L
            )
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.expenses.isEmpty())
        assertEquals("0.00 EGP", state.summaryTotalFormatted)
        collector.cancel()
    }
}
