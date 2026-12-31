package com.markeskanderebied.fils.data

import android.app.Application
import androidx.room.Room
import com.markeskanderebied.fils.core.SearchPattern
import com.markeskanderebied.fils.data.local.ExpenseEntity
import com.markeskanderebied.fils.data.local.FilsDatabase
import java.util.Calendar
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
 * The DAO against a real SQLite database, in memory so it starts empty and the demo
 * seed never gets in the way.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ExpenseDaoTest {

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

    private fun millisOf(year: Int, month: Int, day: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month, day, 12, 0, 0)
        }.timeInMillis

    private suspend fun insert(
        title: String,
        amountMinor: Long,
        dateMillis: Long,
        category: String = "FOOD",
        note: String = ""
    ): Long = database.expenseDao().insert(
        ExpenseEntity(
            title = title,
            amountMinor = amountMinor,
            category = category,
            dateMillis = dateMillis,
            note = note
        )
    )

    @Test
    fun `observeBetween returns only the rows inside the window`() = runTest {
        val dao = database.expenseDao()
        insert("Before", 900L, 500_000L)
        insert("Inside", 1_500L, 1_500_000L)
        insert("After", 700L, 2_500_000L)

        val rows = dao.observeBetween(1_000_000L, 2_000_000L).first()

        assertEquals(1, rows.size)
        assertEquals("Inside", rows.single().title)
    }

    @Test
    fun `observeBetween returns the newest row first`() = runTest {
        val dao = database.expenseDao()
        insert("Older", 100L, 1_100_000L)
        insert("Newer", 200L, 1_900_000L)

        val rows = dao.observeBetween(1_000_000L, 2_000_000L).first()

        assertEquals(listOf("Newer", "Older"), rows.map { it.title })
    }

    @Test
    fun `observeTotalBetween sums only the window`() = runTest {
        val dao = database.expenseDao()
        insert("Inside", 1_500L, 1_500_000L)
        insert("Before", 900L, 500_000L)

        assertEquals(1_500L, dao.observeTotalBetween(1_000_000L, 2_000_000L).first())
    }

    @Test
    fun `observeTotalsByCategory groups the window and puts the biggest first`() = runTest {
        val dao = database.expenseDao()
        insert("Lunch", 5_000L, 1_500_000L, category = "FOOD")
        insert("Coffee", 2_500L, 1_600_000L, category = "FOOD")
        insert("Taxi", 9_000L, 1_700_000L, category = "TRANSPORT")
        insert("Last month", 50_000L, 500_000L, category = "BILLS")

        val totals = dao.observeTotalsByCategory(1_000_000L, 2_000_000L).first()

        assertEquals(2, totals.size)
        assertEquals("TRANSPORT", totals[0].category)
        assertEquals(9_000L, totals[0].totalMinor)
        assertEquals("FOOD", totals[1].category)
        assertEquals(7_500L, totals[1].totalMinor)
    }

    @Test
    fun `update rewrites the stored row`() = runTest {
        val dao = database.expenseDao()
        val id = insert("Coffee", 4_500L, 1_500_000L)
        val stored = dao.observeBetween(0L, Long.MAX_VALUE).first().single()

        dao.update(stored.copy(id = id, title = "Coffee and cake", amountMinor = 6_000L))

        val updated = dao.observeBetween(0L, Long.MAX_VALUE).first().single()
        assertEquals(id, updated.id)
        assertEquals("Coffee and cake", updated.title)
        assertEquals(6_000L, updated.amountMinor)
    }

    @Test
    fun `deleteById removes only that row`() = runTest {
        val dao = database.expenseDao()
        val keep = insert("Keep", 100L, 1_500_000L)
        val drop = insert("Drop", 200L, 1_600_000L)

        dao.deleteById(drop)

        val rows = dao.observeBetween(0L, Long.MAX_VALUE).first()
        assertEquals(listOf(keep), rows.map { it.id })
    }

    @Test
    fun `all returns every expense, oldest first`() = runTest {
        val dao = database.expenseDao()
        insert(title = "Newer", amountMinor = 2_000L, dateMillis = millisOf(2026, Calendar.DECEMBER, 9))
        insert(title = "Older", amountMinor = 1_000L, dateMillis = millisOf(2026, Calendar.DECEMBER, 2))

        val all = dao.all()

        assertEquals(listOf("Older", "Newer"), all.map { it.title })
    }

    @Test
    fun `insertAll writes a batch and hands back its ids`() = runTest {
        val dao = database.expenseDao()

        val ids = dao.insertAll(
            listOf(
                ExpenseEntity(
                    title = "Coffee",
                    amountMinor = 4_500L,
                    category = "FOOD",
                    dateMillis = millisOf(2026, Calendar.DECEMBER, 3),
                    note = ""
                ),
                ExpenseEntity(
                    title = "Train",
                    amountMinor = 12_000L,
                    category = "TRANSPORT",
                    dateMillis = millisOf(2026, Calendar.DECEMBER, 4),
                    note = "coast"
                )
            )
        )

        assertEquals(2, ids.size)
        assertEquals(listOf("Coffee", "Train"), dao.all().map { it.title })
    }

    @Test
    fun `the filtered query keeps one category of the window`() = runTest {
        val dao = database.expenseDao()
        insert(title = "Lunch", amountMinor = 5_000L, dateMillis = millisOf(2026, Calendar.DECEMBER, 3))
        insert(
            title = "Taxi",
            amountMinor = 9_000L,
            dateMillis = millisOf(2026, Calendar.DECEMBER, 4),
            category = "TRANSPORT"
        )
        insert(title = "Outside", amountMinor = 7_000L, dateMillis = millisOf(2026, Calendar.JANUARY, 4))

        val rows = dao.observeFiltered(
            millisOf(2026, Calendar.DECEMBER, 1),
            millisOf(2027, Calendar.JANUARY, 1),
            "TRANSPORT",
            SearchPattern.contains("")
        ).first()

        assertEquals(listOf("Taxi"), rows.map { it.title })
    }

    @Test
    fun `the search matches a title whatever the case`() = runTest {
        val dao = database.expenseDao()
        insert(title = "Lunch with Sara", amountMinor = 5_000L, dateMillis = millisOf(2026, Calendar.DECEMBER, 3))
        insert(title = "Taxi", amountMinor = 9_000L, dateMillis = millisOf(2026, Calendar.DECEMBER, 4))

        val rows = dao.observeFiltered(0L, Long.MAX_VALUE, null, SearchPattern.contains("SARA")).first()

        assertEquals(listOf("Lunch with Sara"), rows.map { it.title })
    }

    @Test
    fun `the search matches the note too`() = runTest {
        val dao = database.expenseDao()
        insert(
            title = "Lunch",
            amountMinor = 5_000L,
            dateMillis = millisOf(2026, Calendar.DECEMBER, 3),
            note = "with Sara"
        )

        val rows = dao.observeFiltered(0L, Long.MAX_VALUE, null, SearchPattern.contains("sara")).first()

        assertEquals(listOf("Lunch"), rows.map { it.title })
    }

    @Test
    fun `a percent sign in the search is a character, not a wildcard`() = runTest {
        val dao = database.expenseDao()
        insert(title = "Sale 50% off", amountMinor = 5_000L, dateMillis = millisOf(2026, Calendar.DECEMBER, 3))
        insert(title = "Sale 500 off", amountMinor = 6_000L, dateMillis = millisOf(2026, Calendar.DECEMBER, 4))

        val rows = dao.observeFiltered(0L, Long.MAX_VALUE, null, SearchPattern.contains("50%")).first()

        assertEquals(listOf("Sale 50% off"), rows.map { it.title })
    }

    @Test
    fun `the filtered total is the sum of the rows the query returns`() = runTest {
        val dao = database.expenseDao()
        insert(title = "Lunch", amountMinor = 5_000L, dateMillis = millisOf(2026, Calendar.DECEMBER, 3))
        insert(title = "Coffee", amountMinor = 2_500L, dateMillis = millisOf(2026, Calendar.DECEMBER, 4))
        insert(
            title = "Taxi",
            amountMinor = 9_000L,
            dateMillis = millisOf(2026, Calendar.DECEMBER, 5),
            category = "TRANSPORT"
        )

        val rows = dao.observeFiltered(0L, Long.MAX_VALUE, "FOOD", SearchPattern.contains("")).first()
        val total = dao.observeFilteredTotal(0L, Long.MAX_VALUE, "FOOD", SearchPattern.contains("")).first()

        assertEquals(7_500L, total)
        assertEquals(rows.sumOf { it.amountMinor }, total)
    }

    @Test
    fun `a search and a category narrow together`() = runTest {
        val dao = database.expenseDao()
        insert(title = "Coffee", amountMinor = 2_500L, dateMillis = millisOf(2026, Calendar.DECEMBER, 3))
        insert(title = "Coffee and cake", amountMinor = 6_000L, dateMillis = millisOf(2026, Calendar.DECEMBER, 4))
        insert(
            title = "Coffee to go",
            amountMinor = 3_000L,
            dateMillis = millisOf(2026, Calendar.DECEMBER, 5),
            category = "TRANSPORT"
        )

        val rows = dao.observeFiltered(0L, Long.MAX_VALUE, "FOOD", SearchPattern.contains("cake")).first()

        assertEquals(listOf("Coffee and cake"), rows.map { it.title })
    }

    @Test
    fun `the repeating query returns only the marked rows`() = runTest {
        val dao = database.expenseDao()
        val rent = insert(title = "Rent", amountMinor = 45_000L, dateMillis = millisOf(2026, Calendar.DECEMBER, 15))
        insert(title = "Coffee", amountMinor = 4_500L, dateMillis = millisOf(2026, Calendar.DECEMBER, 3))
        dao.setRepeating(rent, true)

        assertEquals(listOf("Rent"), dao.recurring().map { it.title })

        dao.setRepeating(rent, false)
        assertTrue(dao.recurring().isEmpty())
    }
}
