package com.markeskanderebied.fils.data.repository

import com.markeskanderebied.fils.data.local.BudgetDao
import com.markeskanderebied.fils.data.local.toDomain
import com.markeskanderebied.fils.data.local.toEntity
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.MonthlyBudget
import com.markeskanderebied.fils.domain.repository.BudgetRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BudgetRepositoryImpl @Inject constructor(
    private val dao: BudgetDao
) : BudgetRepository {

    override fun observeBudgets(): Flow<List<MonthlyBudget>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun setBudget(budget: MonthlyBudget) = dao.upsert(budget.toEntity())

    override suspend fun clearBudget(category: Category) = dao.deleteByCategory(category.name)
}
