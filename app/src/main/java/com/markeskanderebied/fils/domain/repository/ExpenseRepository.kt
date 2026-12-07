package com.markeskanderebied.fils.domain.repository

import com.markeskanderebied.fils.domain.model.Expense
import kotlinx.coroutines.flow.Flow

interface ExpenseRepository {
    fun observeExpenses(): Flow<List<Expense>>
    fun observeTotal(startMillis: Long, endMillisExclusive: Long): Flow<Long>
    suspend fun add(expense: Expense): Long
    suspend fun update(expense: Expense)
    suspend fun delete(id: Long)
}
