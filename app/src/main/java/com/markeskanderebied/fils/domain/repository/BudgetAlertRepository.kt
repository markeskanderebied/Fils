package com.markeskanderebied.fils.domain.repository

import com.markeskanderebied.fils.domain.model.Category

/** What has already been alerted, so a category only speaks up once a month. */
interface BudgetAlertRepository {
    suspend fun alreadyAlerted(category: Category, monthStartMillis: Long): Boolean
    suspend fun recordAlert(category: Category, monthStartMillis: Long, alertedAtMillis: Long)
}
