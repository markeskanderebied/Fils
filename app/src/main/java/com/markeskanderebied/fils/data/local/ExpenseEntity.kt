package com.markeskanderebied.fils.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val amountMinor: Long,
    val category: String,
    val dateMillis: Long,
    val note: String,
    /** True on the newest occurrence of a monthly repeat. */
    @ColumnInfo(defaultValue = "0")
    val repeatMonthly: Boolean = false
)
