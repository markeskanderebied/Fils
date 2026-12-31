package com.markeskanderebied.fils.data

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import com.markeskanderebied.fils.data.local.BudgetAlertEntity
import com.markeskanderebied.fils.data.local.BudgetEntity
import com.markeskanderebied.fils.data.local.FilsDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Upgrading an installed version 1 database, which is what happens to anyone who
 * already has the app when the budgets table ships. Room validates the schema after
 * the migration, so a wrong column type or a missing table fails this test.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class MigrationTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val databaseName = "migration-test.db"

    @Before
    fun startClean() {
        context.deleteDatabase(databaseName)
    }

    @After
    fun leaveClean() {
        context.deleteDatabase(databaseName)
    }

    private fun writeVersionOneDatabase() {
        val file = context.getDatabasePath(databaseName)
        file.parentFile?.mkdirs()
        val database = SQLiteDatabase.openOrCreateDatabase(file, null)
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `expenses` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`title` TEXT NOT NULL, " +
                "`amountMinor` INTEGER NOT NULL, " +
                "`category` TEXT NOT NULL, " +
                "`dateMillis` INTEGER NOT NULL, " +
                "`note` TEXT NOT NULL)"
        )
        database.execSQL(
            "INSERT INTO expenses (title, amountMinor, category, dateMillis, note) " +
                "VALUES ('Old coffee', 4500, 'FOOD', 1000, '')"
        )
        database.version = 1
        database.close()
    }

    @Test
    fun `upgrading from 1 to 2 keeps the expenses and adds an empty budgets table`() = runTest {
        writeVersionOneDatabase()

        val database = Room.databaseBuilder(context, FilsDatabase::class.java, databaseName)
            .addMigrations(
                FilsDatabase.MIGRATION_1_2,
                FilsDatabase.MIGRATION_2_3,
                FilsDatabase.MIGRATION_3_4,
                FilsDatabase.MIGRATION_4_5
            )
            .build()
        try {
            val expenses = database.expenseDao().observeBetween(0L, Long.MAX_VALUE).first()
            assertEquals(1, expenses.size)
            assertEquals("Old coffee", expenses.single().title)
            assertEquals(4_500L, expenses.single().amountMinor)

            assertTrue(database.budgetDao().observeAll().first().isEmpty())
            database.budgetDao().upsert(BudgetEntity(category = "FOOD", amountMinor = 50_000L))
            assertEquals(1, database.budgetDao().observeAll().first().size)
        } finally {
            database.close()
        }
    }

    private fun writeVersionTwoDatabase() {
        writeVersionOneDatabase()
        val file = context.getDatabasePath(databaseName)
        val database = SQLiteDatabase.openOrCreateDatabase(file, null)
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `budgets` (" +
                "`category` TEXT NOT NULL, " +
                "`amountMinor` INTEGER NOT NULL, " +
                "PRIMARY KEY(`category`))"
        )
        database.execSQL("INSERT INTO budgets (category, amountMinor) VALUES ('FOOD', 50000)")
        database.version = 2
        database.close()
    }

    @Test
    fun `upgrading from 2 to 3 keeps the budgets and adds the alert record`() = runTest {
        writeVersionTwoDatabase()

        val database = Room.databaseBuilder(context, FilsDatabase::class.java, databaseName)
            .addMigrations(
                FilsDatabase.MIGRATION_1_2,
                FilsDatabase.MIGRATION_2_3,
                FilsDatabase.MIGRATION_3_4,
                FilsDatabase.MIGRATION_4_5
            )
            .build()
        try {
            assertEquals(1, database.budgetDao().observeAll().first().size)
            assertEquals(0, database.budgetAlertDao().countFor("FOOD", 1_000L))

            database.budgetAlertDao().insert(
                BudgetAlertEntity(category = "FOOD", monthStartMillis = 1_000L, alertedAtMillis = 2_000L)
            )
            assertEquals(1, database.budgetAlertDao().countFor("FOOD", 1_000L))
            assertEquals(0, database.budgetAlertDao().countFor("FOOD", 5_000L))
        } finally {
            database.close()
        }
    }

    @Test
    fun `upgrading from 3 to 4 keeps every expense and adds the repeat flag`() = runTest {
        writeVersionTwoDatabase()
        // A version 3 database is version 2 plus the alert record.
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(databaseName), null).use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `budget_alerts` (" +
                    "`category` TEXT NOT NULL, " +
                    "`monthStartMillis` INTEGER NOT NULL, " +
                    "`alertedAtMillis` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`category`, `monthStartMillis`))"
            )
            db.version = 3
        }

        val database = Room.databaseBuilder(context, FilsDatabase::class.java, databaseName)
            .addMigrations(
                FilsDatabase.MIGRATION_1_2,
                FilsDatabase.MIGRATION_2_3,
                FilsDatabase.MIGRATION_3_4,
                FilsDatabase.MIGRATION_4_5
            )
            .build()
        try {
            val expenses = database.expenseDao().observeBetween(0L, Long.MAX_VALUE).first()
            assertEquals(1, expenses.size)
            assertEquals(false, expenses.single().repeatMonthly)

            database.expenseDao().setRepeating(expenses.single().id, true)
            assertEquals(1, database.expenseDao().recurring().size)
        } finally {
            database.close()
        }
    }

    @Test
    fun `upgrading from 4 to 5 keeps every expense and adds the rate cache`() = runTest {
        writeVersionTwoDatabase()
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(databaseName), null).use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `budget_alerts` (" +
                    "`category` TEXT NOT NULL, " +
                    "`monthStartMillis` INTEGER NOT NULL, " +
                    "`alertedAtMillis` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`category`, `monthStartMillis`))"
            )
            db.execSQL(
                "ALTER TABLE `expenses` ADD COLUMN `repeatMonthly` INTEGER NOT NULL DEFAULT 0"
            )
            db.version = 4
        }

        val database = Room.databaseBuilder(context, FilsDatabase::class.java, databaseName)
            .addMigrations(
                FilsDatabase.MIGRATION_1_2,
                FilsDatabase.MIGRATION_2_3,
                FilsDatabase.MIGRATION_3_4,
                FilsDatabase.MIGRATION_4_5
            )
            .build()
        try {
            assertEquals(1, database.expenseDao().observeBetween(0L, Long.MAX_VALUE).first().size)
            assertEquals(null, database.exchangeRateDao().find("USD"))
        } finally {
            database.close()
        }
    }
}
