package com.markeskanderebied.fils.domain.usecase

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
    operator fun invoke(): Flow<List<Expense>> = repository.observeExpenses()
}

class ObserveMonthlyTotalUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {
    operator fun invoke(range: MonthRange = MonthBounds.current()): Flow<Long> =
        repository.observeTotal(range.startMillis, range.endMillisExclusive)
}

class AddExpenseUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {
    suspend operator fun invoke(draft: ExpenseDraft): Result<Long> {
        if (draft.title.isBlank()) {
            return Result.failure(IllegalArgumentException("Give the expense a name"))
        }
        if (draft.amountMinor <= 0L) {
            return Result.failure(IllegalArgumentException("Amount has to be more than zero"))
        }
        return runCatching { repository.add(draft.toExpense()) }
    }
}

class DeleteExpenseUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {
    suspend operator fun invoke(id: Long) = repository.delete(id)
}
