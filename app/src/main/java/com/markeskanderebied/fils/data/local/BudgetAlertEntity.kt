package com.markeskanderebied.fils.data.local

import androidx.room.Entity

/**
 * One row per category per month that has already been alerted, so a category that
 * crosses its budget speaks up once and then stays quiet until the next month.
 */
@Entity(tableName = "budget_alerts", primaryKeys = ["category", "monthStartMillis"])
data class BudgetAlertEntity(
    val category: String,
    val monthStartMillis: Long,
    val alertedAtMillis: Long
)
