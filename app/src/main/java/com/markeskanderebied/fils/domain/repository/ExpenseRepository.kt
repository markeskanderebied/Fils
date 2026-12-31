package com.markeskanderebied.fils.domain.repository

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.CategoryTotal
import com.markeskanderebied.fils.domain.model.Expense
import kotlinx.coroutines.flow.Flow

interface ExpenseRepository {
    /** Expenses in one half-open window, newest first. */
    fun observeExpenses(startMillis: Long, endMillisExclusive: Long): Flow<List<Expense>>
    fun observeTotal(startMillis: Long, endMillisExclusive: Long): Flow<Long>
    /**
     * The window narrowed by a category and by the search text, newest first. Both
     * narrowings are part of the query, not a pass over the rows afterwards.
     */
    fun observeFilteredExpenses(
        startMillis: Long,
        endMillisExclusive: Long,
        category: Category?,
        query: String
    ): Flow<List<Expense>>
    /** The total of exactly the rows [observeFilteredExpenses] returns. */
    fun observeFilteredTotal(
        startMillis: Long,
        endMillisExclusive: Long,
        category: Category?,
        query: String
    ): Flow<Long>
    /** One total per category in the window, biggest first. */
    fun observeCategoryTotals(startMillis: Long, endMillisExclusive: Long): Flow<List<CategoryTotal>>
    /** The expenses marked as repeating monthly, oldest first. */
    suspend fun recurringExpenses(): List<Expense>
    /** Marks or unmarks one expense as the live repeat for its category of spending. */
    suspend fun setRepeating(id: Long, repeating: Boolean)
    /** Every expense, oldest first, for a full export. */
    suspend fun allExpenses(): List<Expense>
    /** Writes many rows at once, for an import. */
    suspend fun insertAll(expenses: List<Expense>): List<Long>
    suspend fun add(expense: Expense): Long
    suspend fun update(expense: Expense)
    suspend fun delete(id: Long)
}
