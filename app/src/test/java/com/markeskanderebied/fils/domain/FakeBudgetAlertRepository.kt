package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.repository.BudgetAlertRepository

class FakeBudgetAlertRepository : BudgetAlertRepository {

    private val alerted = mutableSetOf<String>()

    override suspend fun alreadyAlerted(category: Category, monthStartMillis: Long): Boolean =
        alerted.contains("${category.name}|$monthStartMillis")

    override suspend fun recordAlert(
        category: Category,
        monthStartMillis: Long,
        alertedAtMillis: Long
    ) {
        alerted += "${category.name}|$monthStartMillis"
    }
}
