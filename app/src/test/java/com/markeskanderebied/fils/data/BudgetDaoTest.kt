package com.markeskanderebied.fils.data

import android.app.Application
import androidx.room.Room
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

/** The budgets table against real SQLite, in memory so each test starts empty. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class BudgetDaoTest {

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
    fun `starts with no budgets`() = runTest {
        assertTrue(database.budgetDao().observeAll().first().isEmpty())
    }

    @Test
    fun `upsert stores a budget`() = runTest {
        database.budgetDao().upsert(BudgetEntity(category = "FOOD", amountMinor = 50_000L))

        val stored = database.budgetDao().observeAll().first().single()
        assertEquals("FOOD", stored.category)
        assertEquals(50_000L, stored.amountMinor)
    }

    @Test
    fun `upsert replaces the budget of the same category`() = runTest {
        val dao = database.budgetDao()
        dao.upsert(BudgetEntity(category = "FOOD", amountMinor = 50_000L))
        dao.upsert(BudgetEntity(category = "FOOD", amountMinor = 75_000L))

        val stored = dao.observeAll().first()
        assertEquals(1, stored.size)
        assertEquals(75_000L, stored.single().amountMinor)
    }

    @Test
    fun `deleteByCategory leaves the other budgets alone`() = runTest {
        val dao = database.budgetDao()
        dao.upsert(BudgetEntity(category = "FOOD", amountMinor = 50_000L))
        dao.upsert(BudgetEntity(category = "BILLS", amountMinor = 90_000L))

        dao.deleteByCategory("FOOD")

        val stored = dao.observeAll().first()
        assertEquals(listOf("BILLS"), stored.map { it.category })
    }
}
