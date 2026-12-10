package com.markeskanderebied.fils.ui.expenses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.markeskanderebied.fils.core.MoneyFormatter
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.model.ExpenseDraft
import com.markeskanderebied.fils.domain.model.MonthlyBudget
import com.markeskanderebied.fils.domain.usecase.AddExpenseUseCase
import com.markeskanderebied.fils.domain.usecase.ClearBudgetUseCase
import com.markeskanderebied.fils.domain.usecase.DeleteExpenseUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveBudgetsUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveExpensesUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveMonthlyTotalUseCase
import com.markeskanderebied.fils.domain.usecase.SetBudgetUseCase
import com.markeskanderebied.fils.domain.usecase.UpdateExpenseUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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

data class ExpenseListUiState(
    /** The current month's expenses, after the category filter. */
    val expenses: List<Expense> = emptyList(),
    val selectedCategory: Category? = null,
    val summaryLabel: String = "Spent this month",
    val summaryTotalFormatted: String = MoneyFormatter.format(0L),
    val summaryExpenseCount: Int = 0,
    val budget: BudgetUiState? = null,
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class ExpenseListViewModel @Inject constructor(
    observeExpenses: ObserveExpensesUseCase,
    observeMonthlyTotal: ObserveMonthlyTotalUseCase,
    observeBudgets: ObserveBudgetsUseCase,
    private val addExpenseUseCase: AddExpenseUseCase,
    private val updateExpenseUseCase: UpdateExpenseUseCase,
    private val deleteExpenseUseCase: DeleteExpenseUseCase,
    private val setBudgetUseCase: SetBudgetUseCase,
    private val clearBudgetUseCase: ClearBudgetUseCase
) : ViewModel() {

    private val errorFlow = MutableStateFlow<String?>(null)
    private val categoryFilter = MutableStateFlow<Category?>(null)

    val uiState: StateFlow<ExpenseListUiState> = combine(
        observeExpenses(),
        observeMonthlyTotal(),
        categoryFilter,
        observeBudgets(),
        errorFlow
    ) { monthExpenses, monthTotalMinor, category, budgets, error ->
        val visible = when (category) {
            null -> monthExpenses
            else -> monthExpenses.filter { it.category == category }
        }
        val spentMinor = visible.sumOf { it.amountMinor }
        ExpenseListUiState(
            expenses = visible,
            selectedCategory = category,
            summaryLabel = if (category == null) "Spent this month" else "${category.label} this month",
            // The unfiltered total comes from SQLite; a filtered one is the sum of the
            // rows already on screen, so the card and the list can never disagree.
            summaryTotalFormatted = MoneyFormatter.format(
                if (category == null) monthTotalMinor else spentMinor
            ),
            summaryExpenseCount = visible.size,
            budget = category?.let { selected -> budgetState(budgets, selected, spentMinor) },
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
}
