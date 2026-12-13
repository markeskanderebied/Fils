package com.markeskanderebied.fils.ui.expenses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.markeskanderebied.fils.core.MoneyFormatter
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.CategoryTotal
import com.markeskanderebied.fils.domain.model.CsvExport
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.model.ExpenseDraft
import com.markeskanderebied.fils.domain.model.MonthlyBudget
import com.markeskanderebied.fils.domain.model.matchesSearch
import com.markeskanderebied.fils.domain.usecase.AddExpenseUseCase
import com.markeskanderebied.fils.domain.usecase.BuildMonthCsvUseCase
import com.markeskanderebied.fils.domain.usecase.ClearBudgetUseCase
import com.markeskanderebied.fils.domain.usecase.DeleteExpenseUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveBudgetsUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveCategoryTotalsUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveExpensesUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveMonthlyTotalUseCase
import com.markeskanderebied.fils.domain.usecase.SetBudgetUseCase
import com.markeskanderebied.fils.domain.usecase.UpdateExpenseUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the card needs to show a budget next to the total, already formatted. */
data class BudgetUiState(
    val limitMinor: Long,
    val limitFormatted: String,
    val remainingFormatted: String,
    val spentFraction: Float,
    val isOverBudget: Boolean
)

/** One bar of the month breakdown. */
data class CategoryBreakdownItem(
    val category: Category,
    val totalFormatted: String,
    val shareFraction: Float,
    val shareLabel: String
)

data class ExpenseListUiState(
    /** The current month's expenses, after the category filter and the search. */
    val expenses: List<Expense> = emptyList(),
    val selectedCategory: Category? = null,
    val searchQuery: String = "",
    val summaryLabel: String = "Spent this month",
    val summaryTotalFormatted: String = MoneyFormatter.format(0L),
    val summaryExpenseCount: Int = 0,
    val budget: BudgetUiState? = null,
    /** How the month splits across categories, biggest first. Empty while filtering. */
    val breakdown: List<CategoryBreakdownItem> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class ExpenseListViewModel @Inject constructor(
    observeExpenses: ObserveExpensesUseCase,
    observeMonthlyTotal: ObserveMonthlyTotalUseCase,
    observeCategoryTotals: ObserveCategoryTotalsUseCase,
    observeBudgets: ObserveBudgetsUseCase,
    private val addExpenseUseCase: AddExpenseUseCase,
    private val updateExpenseUseCase: UpdateExpenseUseCase,
    private val deleteExpenseUseCase: DeleteExpenseUseCase,
    private val setBudgetUseCase: SetBudgetUseCase,
    private val clearBudgetUseCase: ClearBudgetUseCase,
    private val buildMonthCsvUseCase: BuildMonthCsvUseCase
) : ViewModel() {

    private val errorFlow = MutableStateFlow<String?>(null)
    private val categoryFilter = MutableStateFlow<Category?>(null)
    private val searchQuery = MutableStateFlow("")
    private val shareEventFlow = MutableStateFlow<CsvExport?>(null)

    /** A CSV waiting to be handed to the share sheet. The screen clears it when done. */
    val shareEvent: StateFlow<CsvExport?> = shareEventFlow.asStateFlow()

    /**
     * The month's rows and its per-category totals travel together, so the list and the
     * breakdown always describe the same month.
     */
    private val month = combine(
        observeExpenses(),
        observeCategoryTotals()
    ) { rows, totals -> rows to totals }

    /** The two things the user can narrow the month with, kept together for combine. */
    private val filters = combine(categoryFilter, searchQuery) { category, query ->
        category to query
    }

    val uiState: StateFlow<ExpenseListUiState> = combine(
        month,
        observeMonthlyTotal(),
        filters,
        observeBudgets(),
        errorFlow
    ) { monthData, monthTotalMinor, activeFilters, budgets, error ->
        val (monthExpenses, categoryTotals) = monthData
        val (category, query) = activeFilters
        val categoryRows = when (category) {
            null -> monthExpenses
            else -> monthExpenses.filter { it.category == category }
        }
        // The budget watches the whole category this month, so searching inside it
        // never makes a budget look healthier than it is.
        val categorySpentMinor = categoryRows.sumOf { it.amountMinor }
        val visible = categoryRows.filter { it.matchesSearch(query) }
        val spentMinor = visible.sumOf { it.amountMinor }
        ExpenseListUiState(
            expenses = visible,
            selectedCategory = category,
            searchQuery = query,
            summaryLabel = when {
                category != null -> "${category.label} this month"
                query.isNotBlank() -> "Matching this month"
                else -> "Spent this month"
            },
            // The unfiltered total comes from SQLite; a filtered one is the sum of the
            // rows already on screen, so the card and the list can never disagree.
            summaryTotalFormatted = MoneyFormatter.format(
                if (category == null && query.isBlank()) monthTotalMinor else spentMinor
            ),
            summaryExpenseCount = visible.size,
            budget = category?.let { selected -> budgetState(budgets, selected, categorySpentMinor) },
            // The breakdown describes the whole month, so it steps aside while one
            // category is selected and the card already answers the question.
            breakdown = if (category == null) breakdownOf(categoryTotals) else emptyList(),
            isLoading = false,
            error = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExpenseListUiState()
    )

    fun selectCategory(category: Category?) {
        categoryFilter.value = category
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    /** Pass null to remove the budget of the category the list is filtered to. */
    fun saveBudget(amountMinor: Long?) {
        val category = categoryFilter.value ?: return
        submit("Could not save that budget") {
            if (amountMinor == null) {
                clearBudgetUseCase(category)
            } else {
                setBudgetUseCase(MonthlyBudget(category = category, amountMinor = amountMinor))
            }
        }
    }

    fun add(draft: ExpenseDraft) =
        submit("Could not save that expense") { addExpenseUseCase(draft) }

    fun update(expense: Expense, draft: ExpenseDraft) =
        submit("Could not update that expense") { updateExpenseUseCase(expense.id, draft) }

    fun delete(expense: Expense) {
        viewModelScope.launch { deleteExpenseUseCase(expense.id) }
    }

    fun requestCsvExport() {
        viewModelScope.launch {
            runCatching { buildMonthCsvUseCase() }
                .onSuccess { export -> shareEventFlow.value = export }
                .onFailure { failure ->
                    errorFlow.value = failure.message ?: "Could not build the CSV"
                }
        }
    }

    fun csvShared() {
        shareEventFlow.value = null
    }

    fun dismissError() {
        errorFlow.value = null
    }

    /** Runs a write in the view model scope and surfaces any rejection to the screen. */
    private fun submit(fallbackMessage: String, write: suspend () -> Result<*>) {
        viewModelScope.launch {
            write().onFailure { failure ->
                errorFlow.value = failure.message ?: fallbackMessage
            }
        }
    }

    private fun budgetState(
        budgets: List<MonthlyBudget>,
        category: Category,
        spentMinor: Long
    ): BudgetUiState? = budgets.firstOrNull { it.category == category }?.let { budget ->
        val remainingMinor = budget.amountMinor - spentMinor
        BudgetUiState(
            limitMinor = budget.amountMinor,
            limitFormatted = MoneyFormatter.format(budget.amountMinor),
            remainingFormatted = MoneyFormatter.format(abs(remainingMinor)),
            // SetBudgetUseCase refuses anything that is not positive, so this cannot divide by zero.
            spentFraction = (spentMinor.toFloat() / budget.amountMinor).coerceIn(0f, 1f),
            isOverBudget = remainingMinor < 0L
        )
    }

    private fun breakdownOf(totals: List<CategoryTotal>): List<CategoryBreakdownItem> {
        val monthTotalMinor = totals.sumOf { it.totalMinor }
        if (monthTotalMinor <= 0L) return emptyList()
        return totals.map { total ->
            val share = total.totalMinor.toFloat() / monthTotalMinor
            CategoryBreakdownItem(
                category = total.category,
                totalFormatted = MoneyFormatter.format(total.totalMinor),
                shareFraction = share.coerceIn(0f, 1f),
                shareLabel = "${(share * 100).roundToInt()}%"
            )
        }
    }
}
