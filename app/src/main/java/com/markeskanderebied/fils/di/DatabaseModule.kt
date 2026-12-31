package com.markeskanderebied.fils.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.markeskanderebied.fils.data.local.BudgetAlertDao
import com.markeskanderebied.fils.data.local.BudgetDao
import com.markeskanderebied.fils.data.local.DemoExpenses
import com.markeskanderebied.fils.data.local.ExchangeRateDao
import com.markeskanderebied.fils.data.local.ExpenseDao
import com.markeskanderebied.fils.data.local.FilsDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FilsDatabase =
        Room.databaseBuilder(context, FilsDatabase::class.java, FilsDatabase.NAME)
            .addCallback(SeedDemoDataCallback)
            .addMigrations(
                FilsDatabase.MIGRATION_1_2,
                FilsDatabase.MIGRATION_2_3,
                FilsDatabase.MIGRATION_3_4,
                FilsDatabase.MIGRATION_4_5
            )
            .build()

    @Provides
    fun provideExpenseDao(database: FilsDatabase): ExpenseDao = database.expenseDao()

    @Provides
    fun provideBudgetDao(database: FilsDatabase): BudgetDao = database.budgetDao()

    @Provides
    fun provideBudgetAlertDao(database: FilsDatabase): BudgetAlertDao = database.budgetAlertDao()

    @Provides
    fun provideExchangeRateDao(database: FilsDatabase): ExchangeRateDao = database.exchangeRateDao()
}

/**
 * Fills a brand new database with the sample expenses from [DemoExpenses]. Room calls
 * this once, when the file is created, so a second launch never duplicates them.
 */
private object SeedDemoDataCallback : RoomDatabase.Callback() {

    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        DemoExpenses.forMonthOf(System.currentTimeMillis()).forEach { expense ->
            db.execSQL(
                "INSERT INTO expenses (title, amountMinor, category, dateMillis, note) " +
                    "VALUES (?, ?, ?, ?, ?)",
                arrayOf(
                    expense.title,
                    expense.amountMinor,
                    expense.category,
                    expense.dateMillis,
                    expense.note
                )
            )
        }
    }
}
