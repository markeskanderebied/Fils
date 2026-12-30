package com.markeskanderebied.fils.data

import android.app.Application
import androidx.room.Room
import com.markeskanderebied.fils.data.local.BudgetAlertEntity
import com.markeskanderebied.fils.data.local.FilsDatabase
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The record of which budgets have already spoken, against real SQLite. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class BudgetAlertDaoTest {

    private lateinit var database: FilsDatabase

    @Before
    fun openEmptyDatabase() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            FilsDatabase::class.java
        ).build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun `nothing has been alerted on a fresh database`() = runTest {
        assertEquals(0, database.budgetAlertDao().countFor("FOOD", 1_000L))
    }

    @Test
    fun `a recorded alert is remembered for its category and month`() = runTest {
        database.budgetAlertDao().insert(
            BudgetAlertEntity(category = "FOOD", monthStartMillis = 1_000L, alertedAtMillis = 2_000L)
        )

        assertEquals(1, database.budgetAlertDao().countFor("FOOD", 1_000L))
        assertEquals(0, database.budgetAlertDao().countFor("BILLS", 1_000L))
        assertEquals(0, database.budgetAlertDao().countFor("FOOD", 9_000L))
    }

    @Test
    fun `the same alert twice is still one record`() = runTest {
        val dao = database.budgetAlertDao()
        dao.insert(BudgetAlertEntity(category = "FOOD", monthStartMillis = 1_000L, alertedAtMillis = 2_000L))
        dao.insert(BudgetAlertEntity(category = "FOOD", monthStartMillis = 1_000L, alertedAtMillis = 3_000L))

        assertEquals(1, dao.countFor("FOOD", 1_000L))
    }
}
