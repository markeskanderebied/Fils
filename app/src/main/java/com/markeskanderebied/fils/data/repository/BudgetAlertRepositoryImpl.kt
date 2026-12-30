package com.markeskanderebied.fils.data.repository

import com.markeskanderebied.fils.data.local.BudgetAlertDao
import com.markeskanderebied.fils.data.local.BudgetAlertEntity
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.repository.BudgetAlertRepository
import javax.inject.Inject

class BudgetAlertRepositoryImpl @Inject constructor(
    private val dao: BudgetAlertDao
) : BudgetAlertRepository {

    override suspend fun alreadyAlerted(category: Category, monthStartMillis: Long): Boolean =
        dao.countFor(category.name, monthStartMillis) > 0

    override suspend fun recordAlert(
        category: Category,
        monthStartMillis: Long,
        alertedAtMillis: Long
    ) = dao.insert(
        BudgetAlertEntity(
            category = category.name,
            monthStartMillis = monthStartMillis,
            alertedAtMillis = alertedAtMillis
        )
    )
}
