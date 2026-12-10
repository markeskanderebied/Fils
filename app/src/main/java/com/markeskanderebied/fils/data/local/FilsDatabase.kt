package com.markeskanderebied.fils.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ExpenseEntity::class, BudgetEntity::class],
    version = 2,
    exportSchema = true
)
abstract class FilsDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun budgetDao(): BudgetDao

    companion object {
        const val NAME = "fils.db"

        /** Version 2 adds the budgets table. The expenses table is untouched. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `budgets` (" +
                        "`category` TEXT NOT NULL, " +
                        "`amountMinor` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`category`))"
                )
            }
        }
    }
}
