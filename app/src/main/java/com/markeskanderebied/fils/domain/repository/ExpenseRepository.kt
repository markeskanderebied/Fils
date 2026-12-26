package com.markeskanderebied.fils.domain.repository

import com.markeskanderebied.fils.domain.model.CategoryTotal
import com.markeskanderebied.fils.domain.model.Expense
import kotlinx.coroutines.flow.Flow

interface ExpenseRepository {
    /** Expenses in one half-open window, newest first. */
    fun observeExpenses(startMillis: Long, endMillisExclusive: Long): Flow<List<Expense>>
    fun observeTotal(startMillis: Long, endMillisExclusive: Long): Flow<Long>
    /** One total per category in the window, biggest first. */
    fun observeCategoryTotals(startMillis: Long, endMillisExclusive: Long): Flow<List<CategoryTotal>>
    /** Every expense, oldest first, for a full export. */
    suspend fun allExpenses(): List<Expense>
    /** Writes many rows at once, for an import. */
    suspend fun insertAll(expenses: List<Expense>): List<Long>
    suspend fun add(expense: Expense): Long
    suspend fun update(expense: Expense)
    suspend fun delete(id: Long)
}
