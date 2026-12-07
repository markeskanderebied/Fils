package com.markeskanderebied.fils.ui

import com.markeskanderebied.fils.domain.FakeExpenseRepository
import com.markeskanderebied.fils.domain.model.Category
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

    private fun draft(title: String, amountMinor: Long) = ExpenseDraft(
        title = title,
        amountMinor = amountMinor,
        category = Category.FOOD,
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
        assertEquals("0.00 EGP", state.monthTotalFormatted)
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
        assertEquals("125.00 EGP", state.monthTotalFormatted)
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
        assertEquals("200.00 EGP", state.monthTotalFormatted)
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
        assertEquals("125.00 EGP", state.monthTotalFormatted)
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
        assertEquals("0.00 EGP", state.monthTotalFormatted)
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
}
