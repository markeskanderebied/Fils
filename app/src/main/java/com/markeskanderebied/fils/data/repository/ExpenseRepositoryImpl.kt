package com.markeskanderebied.fils.data.repository

import com.markeskanderebied.fils.core.SearchPattern
import com.markeskanderebied.fils.data.local.ExpenseDao
import com.markeskanderebied.fils.data.local.toDomain
import com.markeskanderebied.fils.data.local.toEntity
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.CategoryTotal
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.repository.ExpenseRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ExpenseRepositoryImpl @Inject constructor(
    private val dao: ExpenseDao
) : ExpenseRepository {

    override fun observeExpenses(startMillis: Long, endMillisExclusive: Long): Flow<List<Expense>> =
        dao.observeBetween(startMillis, endMillisExclusive)
            .map { rows -> rows.map { it.toDomain() } }

    override fun observeTotal(startMillis: Long, endMillisExclusive: Long): Flow<Long> =
        dao.observeTotalBetween(startMillis, endMillisExclusive)

    override fun observeFilteredExpenses(
        startMillis: Long,
        endMillisExclusive: Long,
        category: Category?,
        query: String
    ): Flow<List<Expense>> =
        dao.observeFiltered(startMillis, endMillisExclusive, category?.name, SearchPattern.contains(query))
            .map { rows -> rows.map { it.toDomain() } }

    override fun observeFilteredTotal(
        startMillis: Long,
        endMillisExclusive: Long,
        category: Category?,
        query: String
    ): Flow<Long> =
        dao.observeFilteredTotal(
            startMillis,
            endMillisExclusive,
            category?.name,
            SearchPattern.contains(query)
        )

    override fun observeCategoryTotals(
        startMillis: Long,
        endMillisExclusive: Long
    ): Flow<List<CategoryTotal>> =
        dao.observeTotalsByCategory(startMillis, endMillisExclusive).map { rows ->
            rows.map { row -> CategoryTotal(Category.fromStorage(row.category), row.totalMinor) }
        }

    override suspend fun recurringExpenses(): List<Expense> = dao.recurring().map { it.toDomain() }

    override suspend fun setRepeating(id: Long, repeating: Boolean) = dao.setRepeating(id, repeating)

    override suspend fun allExpenses(): List<Expense> = dao.all().map { it.toDomain() }

    override suspend fun insertAll(expenses: List<Expense>) =
        dao.insertAll(expenses.map { it.toEntity() })

    override suspend fun add(expense: Expense): Long = dao.insert(expense.toEntity())

    override suspend fun update(expense: Expense) = dao.update(expense.toEntity())

    override suspend fun delete(id: Long) = dao.deleteById(id)
}
