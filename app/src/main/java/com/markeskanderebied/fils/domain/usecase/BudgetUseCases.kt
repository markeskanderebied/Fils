package com.markeskanderebied.fils.domain.usecase

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.MonthlyBudget
import com.markeskanderebied.fils.domain.repository.BudgetRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveBudgetsUseCase @Inject constructor(
    private val repository: BudgetRepository
) {
    operator fun invoke(): Flow<List<MonthlyBudget>> = repository.observeBudgets()
}

class SetBudgetUseCase @Inject constructor(
    private val repository: BudgetRepository
) {
    suspend operator fun invoke(budget: MonthlyBudget): Result<Unit> {
        if (budget.amountMinor <= 0L) {
            return Result.failure(IllegalArgumentException("A budget has to be more than zero"))
        }
        return runCatching { repository.setBudget(budget) }
    }
}

class ClearBudgetUseCase @Inject constructor(
    private val repository: BudgetRepository
) {
    suspend operator fun invoke(category: Category): Result<Unit> =
        runCatching { repository.clearBudget(category) }
}
