package com.markeskanderebied.fils.data.local

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.MonthlyBudget

fun BudgetEntity.toDomain(): MonthlyBudget = MonthlyBudget(
    category = Category.fromStorage(category),
    amountMinor = amountMinor
)

fun MonthlyBudget.toEntity(): BudgetEntity = BudgetEntity(
    category = category.name,
    amountMinor = amountMinor
)
