package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.CategoryTotal
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class FakeExpenseRepository : ExpenseRepository {

    companion object {
        const val READ_FAILURE = "The database is not available"
    }

    private val expenses = MutableStateFlow<List<Expense>>(emptyList())

    /** Flip this on to make every read throw, the way a database that cannot open does. */
    var failReads: Boolean = false

    override fun observeExpenses(
        startMillis: Long,
        endMillisExclusive: Long
    ): Flow<List<Expense>> = read { rows ->
        rows.filter { it.dateMillis >= startMillis && it.dateMillis < endMillisExclusive }
            .sortedByDescending { it.dateMillis }
    }

    override fun observeTotal(startMillis: Long, endMillisExclusive: Long): Flow<Long> =
        read { rows ->
            rows.filter { it.dateMillis >= startMillis && it.dateMillis < endMillisExclusive }
                .sumOf { it.amountMinor }
        }

    override fun observeCategoryTotals(
        startMillis: Long,
        endMillisExclusive: Long
    ): Flow<List<CategoryTotal>> = read { rows ->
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

    override suspend fun allExpenses(): List<Expense> =
        expenses.value.sortedWith(compareBy({ it.dateMillis }, { it.id }))

    override suspend fun insertAll(expenses: List<Expense>): List<Long> {
        val added = mutableListOf<Long>()
        var nextId = (this.expenses.value.maxOfOrNull { it.id } ?: 0L) + 1L
        expenses.forEach { expense ->
            this.expenses.value = this.expenses.value + expense.copy(id = nextId)
            added += nextId
            nextId++
        }
        return added
    }

    override suspend fun delete(id: Long) {
        expenses.value = expenses.value.filterNot { it.id == id }
    }

    /** Every read goes through here, so one flag can break all of them at once. */
    private fun <T> read(query: (List<Expense>) -> T): Flow<T> =
        if (failReads) {
            flow { throw IllegalStateException(READ_FAILURE) }
        } else {
            expenses.map(query)
        }
}
