package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.CategoryTotal
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeExpenseRepository : ExpenseRepository {

    private val expenses = MutableStateFlow<List<Expense>>(emptyList())

    override fun observeExpenses(
        startMillis: Long,
        endMillisExclusive: Long
    ): Flow<List<Expense>> =
        expenses.map { rows ->
            rows.filter { it.dateMillis >= startMillis && it.dateMillis < endMillisExclusive }
                .sortedByDescending { it.dateMillis }
        }

    override fun observeTotal(startMillis: Long, endMillisExclusive: Long): Flow<Long> =
        expenses.map { rows ->
            rows.filter { it.dateMillis >= startMillis && it.dateMillis < endMillisExclusive }
                .sumOf { it.amountMinor }
        }

    override fun observeCategoryTotals(
        startMillis: Long,
        endMillisExclusive: Long
    ): Flow<List<CategoryTotal>> =
        expenses.map { rows ->
            rows.filter { it.dateMillis >= startMillis && it.dateMillis < endMillisExclusive }
                .groupBy { it.category }
                .map { (category, group) -> CategoryTotal(category, group.sumOf { it.amountMinor }) }
                .sortedByDescending { it.totalMinor }
        }

    override suspend fun add(expense: Expense): Long {
        val nextId = (expenses.value.maxOfOrNull { it.id } ?: 0L) + 1L
        expenses.value = expenses.value + expense.copy(id = nextId)
        return nextId
    }

    override suspend fun update(expense: Expense) {
        expenses.value = expenses.value.map { existing ->
            if (existing.id == expense.id) expense else existing
        }
    }

    override suspend fun delete(id: Long) {
        expenses.value = expenses.value.filterNot { it.id == id }
    }
}
