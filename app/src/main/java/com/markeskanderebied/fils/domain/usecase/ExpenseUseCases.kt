package com.markeskanderebied.fils.domain.usecase

import com.markeskanderebied.fils.domain.model.CategoryTotal
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.model.ExpenseDraft
import com.markeskanderebied.fils.domain.model.MonthBounds
import com.markeskanderebied.fils.domain.model.MonthRange
import com.markeskanderebied.fils.domain.model.toExpense
import com.markeskanderebied.fils.domain.repository.ExpenseRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveExpensesUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {
    operator fun invoke(range: MonthRange = MonthBounds.current()): Flow<List<Expense>> =
        repository.observeExpenses(range.startMillis, range.endMillisExclusive)
}

class ObserveMonthlyTotalUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {
    operator fun invoke(range: MonthRange = MonthBounds.current()): Flow<Long> =
        repository.observeTotal(range.startMillis, range.endMillisExclusive)
}

class ObserveCategoryTotalsUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {
    operator fun invoke(range: MonthRange = MonthBounds.current()): Flow<List<CategoryTotal>> =
        repository.observeCategoryTotals(range.startMillis, range.endMillisExclusive)
}

class AddExpenseUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {
    suspend operator fun invoke(draft: ExpenseDraft): Result<Long> {
        rejectDraft(draft)?.let { return Result.failure(it) }
        return runCatching { repository.add(draft.toExpense()) }
    }
}

class UpdateExpenseUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {
    suspend operator fun invoke(expenseId: Long, draft: ExpenseDraft): Result<Unit> {
        rejectDraft(draft)?.let { return Result.failure(it) }
        return runCatching { repository.update(draft.toExpense().copy(id = expenseId)) }
    }
}

class DeleteExpenseUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {
    suspend operator fun invoke(id: Long) = repository.delete(id)
}

class RestoreExpenseUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {
    /** Puts a deleted expense back exactly as it was, id and all. */
    suspend operator fun invoke(expense: Expense): Result<Long> =
        runCatching { repository.add(expense) }
}

/**
 * The rules a draft has to pass before it is written, shared by add and edit so the
 * two paths can never disagree about what a usable expense looks like.
 * Returns null when the draft is fine.
 */
private fun rejectDraft(draft: ExpenseDraft): IllegalArgumentException? = when {
    draft.title.isBlank() -> IllegalArgumentException("Give the expense a name")
    draft.amountMinor <= 0L -> IllegalArgumentException("Amount has to be more than zero")
    else -> null
}
