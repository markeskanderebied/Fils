package com.markeskanderebied.fils.domain.repository

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.MonthlyBudget
import kotlinx.coroutines.flow.Flow

interface BudgetRepository {
    fun observeBudgets(): Flow<List<MonthlyBudget>>
    suspend fun setBudget(budget: MonthlyBudget)
    suspend fun clearBudget(category: Category)
}
