package com.markeskanderebied.fils.ui

import com.markeskanderebied.fils.core.PeriodLabels
import com.markeskanderebied.fils.domain.FakeBudgetAlertRepository
import com.markeskanderebied.fils.domain.FakeBudgetNotifier
import com.markeskanderebied.fils.domain.FakeBudgetRepository
import com.markeskanderebied.fils.domain.FakeExchangeRateRepository
import com.markeskanderebied.fils.domain.FakeExchangeRateSource
import com.markeskanderebied.fils.domain.FakeHomeWidgetRefresher
import com.markeskanderebied.fils.domain.FakeExpenseRepository
import com.markeskanderebied.fils.domain.FakeSettingsRepository
import com.markeskanderebied.fils.domain.model.Currency
import com.markeskanderebied.fils.domain.model.ExchangeRate
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.model.ExpenseDraft
import com.markeskanderebied.fils.domain.model.MonthBounds
import com.markeskanderebied.fils.domain.usecase.AddExpenseUseCase
import com.markeskanderebied.fils.domain.usecase.BuildMonthCsvUseCase
import com.markeskanderebied.fils.domain.usecase.CheckBudgetAlertsUseCase
import com.markeskanderebied.fils.domain.usecase.ClearBudgetUseCase
import com.markeskanderebied.fils.domain.usecase.DeleteExpenseUseCase
import com.markeskanderebied.fils.domain.usecase.ExportAllExpensesUseCase
import com.markeskanderebied.fils.domain.usecase.ImportExpensesUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveBudgetsUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveCategoryTotalsUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveExchangeRateUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveExpensesUseCase
import com.markeskanderebied.fils.domain.usecase.RefreshExchangeRatesUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveSettingsUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveMonthlyTotalUseCase
import com.markeskanderebied.fils.domain.usecase.RestoreExpenseUseCase
import com.markeskanderebied.fils.domain.usecase.SetBudgetUseCase
import com.markeskanderebied.fils.domain.usecase.UpdateExpenseUseCase
import com.markeskanderebied.fils.ui.expenses.ExpenseListViewModel
import com.markeskanderebied.fils.ui.expenses.SummaryKind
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
    private val budgetRepository = FakeBudgetRepository()
    private val settingsRepository = FakeSettingsRepository()
    private val rateRepository = FakeExchangeRateRepository()
    private val rateSource = FakeExchangeRateSource()

    private fun buildViewModel() = ExpenseListViewModel(
        observeExpenses = ObserveExpensesUseCase(repository),
        observeMonthlyTotal = ObserveMonthlyTotalUseCase(repository),
        observeCategoryTotals = ObserveCategoryTotalsUseCase(repository),
        observeBudgets = ObserveBudgetsUseCase(budgetRepository),
        observeSettings = ObserveSettingsUseCase(settingsRepository),
        observeRate = ObserveExchangeRateUseCase(rateRepository),
        refreshRates = RefreshExchangeRatesUseCase(
            settings = settingsRepository,
            rates = rateRepository,
            source = rateSource
        ),
        addExpenseUseCase = AddExpenseUseCase(repository),
        updateExpenseUseCase = UpdateExpenseUseCase(repository),
        deleteExpenseUseCase = DeleteExpenseUseCase(repository),
        setBudgetUseCase = SetBudgetUseCase(budgetRepository),
        clearBudgetUseCase = ClearBudgetUseCase(budgetRepository),
        buildMonthCsvUseCase = BuildMonthCsvUseCase(repository),
        exportAllExpenses = ExportAllExpensesUseCase(repository),
        importExpenses = ImportExpensesUseCase(repository),
        homeWidget = FakeHomeWidgetRefresher(),
        checkBudgetAlerts = CheckBudgetAlertsUseCase(
            budgets = budgetRepository,
            expenses = repository,
            alerts = FakeBudgetAlertRepository(),
            notifier = FakeBudgetNotifier(),
            settings = settingsRepository
        ),
        restoreExpenseUseCase = RestoreExpenseUseCase(repository)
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
        assertEquals(SummaryKind.SPENT, state.summaryKind)
        assertNull(state.budget)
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
        assertEquals(SummaryKind.CATEGORY, state.summaryKind)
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
        assertEquals(SummaryKind.SPENT, state.summaryKind)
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
        assertEquals(SummaryKind.CATEGORY, state.summaryKind)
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

    @Test
    fun `a budget on the filtered category shows what is left`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L, category = Category.FOOD))
        advanceUntilIdle()
        viewModel.selectCategory(Category.FOOD)
        advanceUntilIdle()
        viewModel.saveBudget(50_000L)
        advanceUntilIdle()

        val budget = requireNotNull(viewModel.uiState.value.budget)
        assertEquals(50_000L, budget.limitMinor)
        assertEquals("500.00 EGP", budget.limitFormatted)
        assertEquals("375.00 EGP", budget.remainingFormatted)
        assertEquals(0.25f, budget.spentFraction, 0.001f)
        assertTrue(!budget.isOverBudget)
        collector.cancel()
    }

    @Test
    fun `spending past the budget is flagged as over`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Groceries", amountMinor = 60_000L, category = Category.FOOD))
        advanceUntilIdle()
        viewModel.selectCategory(Category.FOOD)
        advanceUntilIdle()
        viewModel.saveBudget(50_000L)
        advanceUntilIdle()

        val budget = requireNotNull(viewModel.uiState.value.budget)
        assertTrue(budget.isOverBudget)
        assertEquals("100.00 EGP", budget.remainingFormatted)
        assertEquals(1f, budget.spentFraction, 0.001f)
        collector.cancel()
    }

    @Test
    fun `no budget means no budget line on the card`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L, category = Category.FOOD))
        advanceUntilIdle()
        viewModel.selectCategory(Category.FOOD)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.budget)
        collector.cancel()
    }

    @Test
    fun `saving an empty budget removes it`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.selectCategory(Category.BILLS)
        advanceUntilIdle()
        viewModel.saveBudget(90_000L)
        advanceUntilIdle()
        assertEquals(90_000L, requireNotNull(viewModel.uiState.value.budget).limitMinor)

        viewModel.saveBudget(null)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.budget)
        assertNull(viewModel.uiState.value.error)
        collector.cancel()
    }

    @Test
    fun `the budget follows the selected category`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.selectCategory(Category.FOOD)
        advanceUntilIdle()
        viewModel.saveBudget(50_000L)
        advanceUntilIdle()

        viewModel.selectCategory(Category.TRANSPORT)
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.budget)

        viewModel.selectCategory(Category.FOOD)
        advanceUntilIdle()
        assertEquals(50_000L, requireNotNull(viewModel.uiState.value.budget).limitMinor)
        collector.cancel()
    }

    @Test
    fun `the breakdown splits the month by category, biggest first`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L, category = Category.FOOD))
        viewModel.add(draft(title = "Coffee", amountMinor = 2_500L, category = Category.FOOD))
        viewModel.add(draft(title = "Taxi", amountMinor = 3_000L, category = Category.TRANSPORT))
        advanceUntilIdle()

        val breakdown = viewModel.uiState.value.breakdown
        assertEquals(2, breakdown.size)
        assertEquals(Category.FOOD, breakdown[0].category)
        assertEquals("150.00 EGP", breakdown[0].totalFormatted)
        assertEquals("83%", breakdown[0].shareLabel)
        assertEquals(0.8333f, breakdown[0].shareFraction, 0.001f)
        assertEquals(Category.TRANSPORT, breakdown[1].category)
        assertEquals("30.00 EGP", breakdown[1].totalFormatted)
        assertEquals("17%", breakdown[1].shareLabel)
        collector.cancel()
    }

    @Test
    fun `the breakdown steps aside while a category is filtered`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L, category = Category.FOOD))
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.breakdown.size)

        viewModel.selectCategory(Category.FOOD)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.breakdown.isEmpty())

        viewModel.selectCategory(null)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.breakdown.size)
        collector.cancel()
    }

    @Test
    fun `an empty month has no breakdown`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.breakdown.isEmpty())
        collector.cancel()
    }

    @Test
    fun `exporting hands the screen a csv file for the month`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L))
        advanceUntilIdle()

        viewModel.requestCsvExport()
        advanceUntilIdle()

        val export = requireNotNull(viewModel.shareEvent.value)
        assertTrue(export.fileName.endsWith(".csv"))
        assertTrue(export.content.startsWith("Date,Title,Category,Amount,Note"))
        assertTrue(export.content.contains("Lunch"))
        assertTrue(export.content.contains("125.00"))

        viewModel.csvShared()
        assertNull(viewModel.shareEvent.value)
        collector.cancel()
    }

    @Test
    fun `searching narrows the list and the summary`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch with Sara", amountMinor = 12_500L))
        viewModel.add(draft(title = "Taxi home", amountMinor = 3_000L, category = Category.TRANSPORT))
        advanceUntilIdle()

        viewModel.updateSearchQuery("lunch")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("lunch", state.searchQuery)
        assertEquals("Lunch with Sara", state.expenses.single().title)
        assertEquals(SummaryKind.MATCHING, state.summaryKind)
        assertEquals("125.00 EGP", state.summaryTotalFormatted)
        assertEquals(1, state.summaryExpenseCount)
        collector.cancel()
    }

    @Test
    fun `clearing the search brings the month back`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L))
        viewModel.add(draft(title = "Taxi", amountMinor = 3_000L, category = Category.TRANSPORT))
        advanceUntilIdle()

        viewModel.updateSearchQuery("taxi")
        advanceUntilIdle()
        viewModel.updateSearchQuery("")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.expenses.size)
        assertEquals(SummaryKind.SPENT, state.summaryKind)
        assertEquals("155.00 EGP", state.summaryTotalFormatted)
        collector.cancel()
    }

    @Test
    fun `a search with no matches leaves an empty list and a zero summary`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L))
        advanceUntilIdle()

        viewModel.updateSearchQuery("pharmacy")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.expenses.isEmpty())
        assertEquals(SummaryKind.MATCHING, state.summaryKind)
        assertEquals("0.00 EGP", state.summaryTotalFormatted)
        assertEquals(0, state.summaryExpenseCount)
        collector.cancel()
    }

    @Test
    fun `search and category filter compose`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L, category = Category.FOOD))
        viewModel.add(draft(title = "Coffee", amountMinor = 2_500L, category = Category.FOOD))
        viewModel.add(draft(title = "Taxi", amountMinor = 3_000L, category = Category.TRANSPORT))
        advanceUntilIdle()

        viewModel.selectCategory(Category.FOOD)
        viewModel.updateSearchQuery("coffee")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Coffee", state.expenses.single().title)
        assertEquals(SummaryKind.CATEGORY, state.summaryKind)
        assertEquals("25.00 EGP", state.summaryTotalFormatted)
        collector.cancel()
    }

    @Test
    fun `the budget keeps watching the whole category while searching`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L, category = Category.FOOD))
        viewModel.add(draft(title = "Coffee", amountMinor = 2_500L, category = Category.FOOD))
        advanceUntilIdle()
        viewModel.selectCategory(Category.FOOD)
        advanceUntilIdle()
        viewModel.saveBudget(50_000L)
        advanceUntilIdle()

        viewModel.updateSearchQuery("lunch")
        advanceUntilIdle()

        val budget = requireNotNull(viewModel.uiState.value.budget)
        assertEquals("350.00 EGP", budget.remainingFormatted)
        collector.cancel()
    }

    @Test
    fun `a custom range shows the rows of that window`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        val lastMonthMoment = MonthBounds.current().startMillis - 1L
        repository.add(
            Expense(
                title = "Last month",
                amountMinor = 50_000L,
                category = Category.FOOD,
                dateMillis = lastMonthMoment
            )
        )
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.expenses.isEmpty())

        val range = MonthBounds.of(lastMonthMoment)
        viewModel.setPeriod(range.startMillis, range.endMillisExclusive)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Last month", state.expenses.single().title)
        assertEquals("500.00 EGP", state.summaryTotalFormatted)
        assertEquals(range.startMillis, state.periodStartMillis)
        assertEquals(range.endMillisExclusive, state.periodEndMillisExclusive)
        assertEquals(SummaryKind.SPENT, state.summaryKind)
        assertTrue(!state.isCurrentMonth)
        collector.cancel()
    }

    @Test
    fun `going back to this month restores the month`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        val lastMonthMoment = MonthBounds.current().startMillis - 1L
        val range = MonthBounds.of(lastMonthMoment)
        viewModel.setPeriod(range.startMillis, range.endMillisExclusive)
        advanceUntilIdle()
        assertTrue(!viewModel.uiState.value.isCurrentMonth)

        viewModel.useCurrentMonth()
        advanceUntilIdle()

        assertEquals(SummaryKind.SPENT, viewModel.uiState.value.summaryKind)
        assertEquals(
            MonthBounds.current().startMillis,
            viewModel.uiState.value.periodStartMillis
        )
        collector.cancel()
    }

    @Test
    fun `budgets only apply while the current month is on screen`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L, category = Category.FOOD))
        advanceUntilIdle()
        viewModel.selectCategory(Category.FOOD)
        advanceUntilIdle()
        viewModel.saveBudget(50_000L)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.canSetBudget)
        assertTrue(viewModel.uiState.value.budget != null)

        val range = MonthBounds.of(MonthBounds.current().startMillis - 1L)
        viewModel.setPeriod(range.startMillis, range.endMillisExclusive)
        advanceUntilIdle()

        assertTrue(!viewModel.uiState.value.canSetBudget)
        assertNull(viewModel.uiState.value.budget)
        collector.cancel()
    }

    @Test
    fun `the export follows the range on screen`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        val lastMonthMoment = MonthBounds.current().startMillis - 1L
        repository.add(
            Expense(
                title = "Last month",
                amountMinor = 50_000L,
                category = Category.FOOD,
                dateMillis = lastMonthMoment
            )
        )
        advanceUntilIdle()

        val range = MonthBounds.of(lastMonthMoment)
        viewModel.setPeriod(range.startMillis, range.endMillisExclusive)
        advanceUntilIdle()

        viewModel.requestCsvExport()
        advanceUntilIdle()

        val export = requireNotNull(viewModel.shareEvent.value)
        assertTrue(export.content.contains("Last month"))
        collector.cancel()
    }

    @Test
    fun `deleting offers an undo that brings the expense back`() = runTest {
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
        assertTrue(viewModel.uiState.value.expenses.isEmpty())
        assertEquals(saved.id, requireNotNull(viewModel.undoEvent.value).id)

        viewModel.undoDelete()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Lunch", state.expenses.single().title)
        assertEquals("125.00 EGP", state.summaryTotalFormatted)
        assertNull(viewModel.undoEvent.value)
        collector.cancel()
    }

    @Test
    fun `letting the undo offer go leaves the expense deleted`() = runTest {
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
        viewModel.clearUndo()
        advanceUntilIdle()

        assertNull(viewModel.undoEvent.value)
        assertTrue(viewModel.uiState.value.expenses.isEmpty())
        assertEquals("0.00 EGP", viewModel.uiState.value.summaryTotalFormatted)
        collector.cancel()
    }

    @Test
    fun `the arrows walk back a month and forward again`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        val thisMonth = MonthBounds.current()
        val previousMonth = MonthBounds.of(thisMonth.startMillis - 1L)
        repository.add(
            Expense(
                title = "Last month",
                amountMinor = 50_000L,
                category = Category.FOOD,
                dateMillis = previousMonth.startMillis + 1_000L
            )
        )
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.expenses.isEmpty())
        assertTrue(!viewModel.uiState.value.canGoForward)
        assertEquals(
            PeriodLabels.month(thisMonth.startMillis),
            viewModel.uiState.value.periodTitle
        )

        viewModel.previousMonth()
        advanceUntilIdle()

        var state = viewModel.uiState.value
        assertEquals("Last month", state.expenses.single().title)
        assertEquals(PeriodLabels.month(previousMonth.startMillis), state.periodTitle)
        assertTrue(state.canGoForward)

        viewModel.nextMonth()
        advanceUntilIdle()

        state = viewModel.uiState.value
        assertTrue(state.expenses.isEmpty())
        assertEquals(PeriodLabels.month(thisMonth.startMillis), state.periodTitle)
        assertTrue(!state.canGoForward)

        viewModel.nextMonth()
        advanceUntilIdle()
        assertEquals(
            PeriodLabels.month(thisMonth.startMillis),
            viewModel.uiState.value.periodTitle
        )
        collector.cancel()
    }

    @Test
    fun `the budget card comes and goes as the month changes`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L, category = Category.FOOD))
        advanceUntilIdle()
        viewModel.selectCategory(Category.FOOD)
        advanceUntilIdle()
        viewModel.saveBudget(50_000L)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.canSetBudget)
        assertTrue(viewModel.uiState.value.budget != null)

        viewModel.previousMonth()
        advanceUntilIdle()
        assertTrue(!viewModel.uiState.value.canSetBudget)
        assertNull(viewModel.uiState.value.budget)

        viewModel.nextMonth()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.canSetBudget)
        assertEquals(
            "375.00 EGP",
            requireNotNull(viewModel.uiState.value.budget).remainingFormatted
        )
        collector.cancel()
    }

    @Test
    fun `the chosen currency is what the amounts are shown in`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.add(draft(title = "Lunch", amountMinor = 12_500L))
        advanceUntilIdle()
        assertEquals("EGP", viewModel.uiState.value.currencyCode)

        settingsRepository.setCurrency(Currency.USD)
        advanceUntilIdle()

        // No rate has been fetched yet, so the amount stays in pounds rather than
        // wearing a currency it was never converted into.
        val withoutRate = viewModel.uiState.value
        assertEquals("USD", withoutRate.currencyCode)
        assertEquals("125.00 EGP", withoutRate.summaryTotalFormatted)
        assertEquals(false, withoutRate.rate?.hasRate)

        rateRepository.store(
            ExchangeRate(
                code = "USD",
                perEgp = 0.02,
                providerUpdatedAtMillis = 1_788_134_551_000L,
                fetchedAtMillis = 1_788_134_551_000L
            )
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("2.50 USD", state.summaryTotalFormatted)
        assertEquals("0.0200", state.rate?.perEgp)
        assertEquals(true, state.rate?.hasRate)
        collector.cancel()
    }

    @Test
    fun `a failed read shows an error and retry brings the list back`() = runTest {
        repository.failReads = true
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        val broken = viewModel.uiState.value
        assertTrue(broken.loadFailed)
        assertTrue(broken.expenses.isEmpty())
        assertTrue(!broken.isLoading)
        assertTrue(broken.isCurrentMonth)

        repository.failReads = false
        viewModel.retry()
        advanceUntilIdle()

        val healed = viewModel.uiState.value
        assertTrue(!healed.loadFailed)
        assertTrue(healed.expenses.isEmpty())
        assertEquals("0.00 EGP", healed.summaryTotalFormatted)
        collector.cancel()
    }

    @Test
    fun `an empty past month keeps its own label and is not an error`() = runTest {
        val viewModel = buildViewModel()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.previousMonth()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.expenses.isEmpty())
        assertTrue(!state.loadFailed)
        assertTrue(!state.isCurrentMonth)
        assertEquals(
            PeriodLabels.month(
                MonthBounds.of(MonthBounds.current().startMillis - 1L).startMillis
            ),
            state.periodTitle
        )
        // The card names the month instead of spelling out the dates it covers.
        assertEquals(SummaryKind.SPENT, state.summaryKind)
        collector.cancel()
    }

}
