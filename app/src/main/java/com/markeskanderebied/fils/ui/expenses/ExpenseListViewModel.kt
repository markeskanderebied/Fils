package com.markeskanderebied.fils.ui.expenses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.markeskanderebied.fils.core.MoneyFormatter
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.model.ExpenseDraft
import com.markeskanderebied.fils.domain.usecase.AddExpenseUseCase
import com.markeskanderebied.fils.domain.usecase.DeleteExpenseUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveExpensesUseCase
import com.markeskanderebied.fils.domain.usecase.ObserveMonthlyTotalUseCase
import com.markeskanderebied.fils.domain.usecase.UpdateExpenseUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExpenseListUiState(
    /** The current month's expenses, after the category filter. */
    val expenses: List<Expense> = emptyList(),
    val selectedCategory: Category? = null,
    val summaryLabel: String = "Spent this month",
    val summaryTotalFormatted: String = MoneyFormatter.format(0L),
    val summaryExpenseCount: Int = 0,
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class ExpenseListViewModel @Inject constructor(
    observeExpenses: ObserveExpensesUseCase,
    observeMonthlyTotal: ObserveMonthlyTotalUseCase,
    private val addExpenseUseCase: AddExpenseUseCase,
    private val updateExpenseUseCase: UpdateExpenseUseCase,
    private val deleteExpenseUseCase: DeleteExpenseUseCase
) : ViewModel() {

    private val errorFlow = MutableStateFlow<String?>(null)
    private val categoryFilter = MutableStateFlow<Category?>(null)

    val uiState: StateFlow<ExpenseListUiState> = combine(
        observeExpenses(),
        observeMonthlyTotal(),
        categoryFilter,
        errorFlow
    ) { monthExpenses, monthTotalMinor, category, error ->
        val visible = when (category) {
            null -> monthExpenses
            else -> monthExpenses.filter { it.category == category }
        }
        ExpenseListUiState(
            expenses = visible,
            selectedCategory = category,
            summaryLabel = if (category == null) "Spent this month" else "${category.label} this month",
            // The unfiltered total comes from SQLite; a filtered one is the sum of the
            // rows already on screen, so the card and the list can never disagree.
            summaryTotalFormatted = MoneyFormatter.format(
                if (category == null) monthTotalMinor else visible.sumOf { it.amountMinor }
            ),
            summaryExpenseCount = visible.size,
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
}
