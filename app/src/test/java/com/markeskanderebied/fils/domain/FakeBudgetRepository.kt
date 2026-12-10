package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.MonthlyBudget
import com.markeskanderebied.fils.domain.repository.BudgetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeBudgetRepository : BudgetRepository {

    private val budgets = MutableStateFlow<List<MonthlyBudget>>(emptyList())

    override fun observeBudgets(): Flow<List<MonthlyBudget>> = budgets

    override suspend fun setBudget(budget: MonthlyBudget) {
        budgets.value = budgets.value.filterNot { it.category == budget.category } + budget
    }

    override suspend fun clearBudget(category: Category) {
        budgets.value = budgets.value.filterNot { it.category == category }
    }
}
