package com.markeskanderebied.fils.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.markeskanderebied.fils.core.SearchPattern
import com.markeskanderebied.fils.data.local.BudgetEntity
import com.markeskanderebied.fils.data.local.ExpenseEntity
import com.markeskanderebied.fils.data.local.FilsDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The DAO on Android itself, against real SQLite. The Robolectric tests cover the
 * same ground on the JVM; this one proves the queries on a device or emulator, where
 * the SQLite build and the generated Room code are the ones users run.
 *
 * The method names are plain camelCase on purpose: a Kotlin name in backticks becomes
 * part of the generated class names, and D8 refuses spaces in those below DEX 040.
 */
@RunWith(AndroidJUnit4::class)
class ExpenseDaoInstrumentedTest {

    private lateinit var database: FilsDatabase

    @Before
    fun openEmptyDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, FilsDatabase::class.java).build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun insert(
        title: String,
        amountMinor: Long,
        dateMillis: Long,
        category: String = "FOOD",
        note: String = ""
    ): Long = runBlocking {
        database.expenseDao().insert(
            ExpenseEntity(
                title = title,
                amountMinor = amountMinor,
                category = category,
                dateMillis = dateMillis,
                note = note
            )
        )
    }

    @Test
    fun windowQueryKeepsOnlyTheRowsInsideIt() = runBlocking {
        insert("Before", 900L, 500_000L)
        insert("Inside", 1_500L, 1_500_000L)
        insert("After", 700L, 2_500_000L)

        val rows = database.expenseDao().observeBetween(1_000_000L, 2_000_000L).first()

        assertEquals(listOf("Inside"), rows.map { it.title })
        assertEquals(
            1_500L,
            database.expenseDao().observeTotalBetween(1_000_000L, 2_000_000L).first()
        )
    }

    @Test
    fun categoryTotalsAreGroupedAndOrdered() = runBlocking {
        insert("Lunch", 5_000L, 1_500_000L, category = "FOOD")
        insert("Coffee", 2_500L, 1_600_000L, category = "FOOD")
        insert("Taxi", 9_000L, 1_700_000L, category = "TRANSPORT")

        val totals = database.expenseDao().observeTotalsByCategory(1_000_000L, 2_000_000L).first()

        assertEquals(listOf("TRANSPORT", "FOOD"), totals.map { it.category })
        assertEquals(listOf(9_000L, 7_500L), totals.map { it.totalMinor })
    }

    @Test
    fun updateAndDeleteReachTheStoredRow() = runBlocking {
        val dao = database.expenseDao()
        val id = insert("Coffee", 4_500L, 1_500_000L)
        val stored = dao.observeBetween(0L, Long.MAX_VALUE).first().single()

        dao.update(stored.copy(id = id, title = "Coffee and cake", amountMinor = 6_000L))
        val updated = dao.observeBetween(0L, Long.MAX_VALUE).first().single()
        assertEquals("Coffee and cake", updated.title)
        assertEquals(6_000L, updated.amountMinor)

        dao.deleteById(id)
        assertTrue(dao.observeBetween(0L, Long.MAX_VALUE).first().isEmpty())
    }

    @Test
    fun budgetUpsertsOverTheSameCategory() = runBlocking {
        val dao = database.budgetDao()
        dao.upsert(BudgetEntity(category = "FOOD", amountMinor = 50_000L))
        dao.upsert(BudgetEntity(category = "FOOD", amountMinor = 75_000L))

        val stored = dao.observeAll().first()
        assertEquals(1, stored.size)
        assertEquals(75_000L, stored.single().amountMinor)
    }

    @Test
    fun filteredQueryAppliesCategoryAndSearch() = runBlocking {
        val dao = database.expenseDao()
        insert("Coffee", 2_500L, 1_500_000L)
        insert("Coffee and cake", 6_000L, 1_600_000L)
        insert("Coffee to go", 3_000L, 1_700_000L, category = "TRANSPORT")
        insert("Taxi", 9_000L, 1_800_000L, category = "TRANSPORT", note = "late night")

        val food = dao.observeFiltered(0L, Long.MAX_VALUE, "FOOD", SearchPattern.contains("coffee")).first()
        assertEquals(listOf("Coffee and cake", "Coffee"), food.map { it.title })
        assertEquals(
            8_500L,
            dao.observeFilteredTotal(0L, Long.MAX_VALUE, "FOOD", SearchPattern.contains("coffee")).first()
        )

        val notes = dao.observeFiltered(0L, Long.MAX_VALUE, null, SearchPattern.contains("night")).first()
        assertEquals(listOf("Taxi"), notes.map { it.title })
    }
}
