package com.markeskanderebied.fils.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ExpenseEntity::class,
        BudgetEntity::class,
        BudgetAlertEntity::class,
        ExchangeRateEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class FilsDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun budgetDao(): BudgetDao
    abstract fun budgetAlertDao(): BudgetAlertDao
    abstract fun exchangeRateDao(): ExchangeRateDao

    companion object {

        /** Version 5 adds the cached exchange rates. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `exchange_rates` (" +
                        "`code` TEXT NOT NULL, " +
                        "`perEgp` REAL NOT NULL, " +
                        "`providerUpdatedAtMillis` INTEGER NOT NULL, " +
                        "`fetchedAtMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`code`))"
                )
            }
        }

        /** Version 4 adds the monthly repeat flag to an expense. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `expenses` ADD COLUMN `repeatMonthly` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        /** Version 3 adds the record of which budgets have already spoken this month. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `budget_alerts` (" +
                        "`category` TEXT NOT NULL, " +
                        "`monthStartMillis` INTEGER NOT NULL, " +
                        "`alertedAtMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`category`, `monthStartMillis`))"
                )
            }
        }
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
