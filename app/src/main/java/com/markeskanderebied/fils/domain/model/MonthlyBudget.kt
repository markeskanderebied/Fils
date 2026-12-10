package com.markeskanderebied.fils.domain.model

/**
 * How much the user allows themselves to spend in one category this month, in minor
 * units. A category has at most one budget, so the category is its identity.
 */
data class MonthlyBudget(
    val category: Category,
    val amountMinor: Long
)
