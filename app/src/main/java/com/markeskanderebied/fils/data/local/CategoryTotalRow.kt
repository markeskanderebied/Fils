package com.markeskanderebied.fils.data.local

/** One row of the GROUP BY in [ExpenseDao.observeTotalsByCategory]. */
data class CategoryTotalRow(
    val category: String,
    val totalMinor: Long
)
