package com.markeskanderebied.fils.domain.model

/** Everything spent in one category inside a window, for the month breakdown. */
data class CategoryTotal(
    val category: Category,
    val totalMinor: Long
)
