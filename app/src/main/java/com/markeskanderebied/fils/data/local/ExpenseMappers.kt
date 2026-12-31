package com.markeskanderebied.fils.data.local

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense

fun ExpenseEntity.toDomain(): Expense = Expense(
    id = id,
    title = title,
    amountMinor = amountMinor,
    category = Category.fromStorage(category),
    dateMillis = dateMillis,
    note = note,
    repeatMonthly = repeatMonthly
)

fun Expense.toEntity(): ExpenseEntity = ExpenseEntity(
    id = id,
    title = title,
    amountMinor = amountMinor,
    category = category.name,
    dateMillis = dateMillis,
    note = note,
    repeatMonthly = repeatMonthly
)
