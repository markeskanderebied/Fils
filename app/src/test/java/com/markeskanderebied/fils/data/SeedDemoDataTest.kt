package com.markeskanderebied.fils.data

import android.app.Application
import android.content.Context
import com.markeskanderebied.fils.data.local.DemoExpenses
import com.markeskanderebied.fils.data.local.FilsDatabase
import com.markeskanderebied.fils.di.DatabaseModule
import com.markeskanderebied.fils.domain.model.MonthBounds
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
 * Opens the database the app actually builds, on a JVM, so the first-launch path is
 * covered by more than the builder unit tests: real SQLite, the real Room schema and
 * the real onCreate callback that inserts the demo rows.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class SeedDemoDataTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Before
    fun startFromNoDatabase() {
        context.deleteDatabase(FilsDatabase.NAME)
    }

    @After
    fun leaveNoDatabase() {
        context.deleteDatabase(FilsDatabase.NAME)
    }

    private suspend fun currentMonthRows(database: FilsDatabase) = MonthBounds.current().let { range ->
        database.expenseDao().observeBetween(range.startMillis, range.endMillisExclusive).first()
    }

    @Test
    fun `a new database opens with the demo expenses already in it`() = runTest {
        val now = System.currentTimeMillis()
        val range = MonthBounds.of(now)
        val database = DatabaseModule.provideDatabase(context)
        try {
            val rows = database.expenseDao()
                .observeBetween(range.startMillis, range.endMillisExclusive)
                .first()
            val expected = DemoExpenses.forMonthOf(now)

            assertEquals(expected.size, rows.size)
            assertEquals(expected.map { it.title }.toSet(), rows.map { it.title }.toSet())
            assertTrue(rows.all { it.amountMinor > 0L })
            assertTrue(rows.all { it.dateMillis in range.startMillis until range.endMillisExclusive })
            assertTrue("the seed should give the month a total", rows.sumOf { it.amountMinor } > 0L)
        } finally {
            database.close()
        }
    }

    @Test
    fun `reopening the database does not seed a second time`() = runTest {
        val first = DatabaseModule.provideDatabase(context)
        val seededCount = currentMonthRows(first).size
        first.close()

        val second = DatabaseModule.provideDatabase(context)
        try {
            assertEquals(seededCount, currentMonthRows(second).size)
        } finally {
            second.close()
        }
    }
}
