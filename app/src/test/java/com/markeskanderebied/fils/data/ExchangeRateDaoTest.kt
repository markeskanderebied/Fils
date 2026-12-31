package com.markeskanderebied.fils.data

import android.app.Application
import androidx.room.Room
import com.markeskanderebied.fils.data.local.ExchangeRateEntity
import com.markeskanderebied.fils.data.local.FilsDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The cached rates against real SQLite: one row per currency, newest wins. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ExchangeRateDaoTest {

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
    fun `a currency with no rate has none`() = runTest {
        assertNull(database.exchangeRateDao().find("USD"))
    }

    @Test
    fun `a stored rate comes back with both dates`() = runTest {
        val dao = database.exchangeRateDao()
        dao.upsert(
            ExchangeRateEntity(
                code = "USD",
                perEgp = 0.0209,
                providerUpdatedAtMillis = 1_000L,
                fetchedAtMillis = 2_000L
            )
        )

        val stored = dao.observe("USD").first()!!
        assertEquals(0.0209, stored.perEgp, 0.00001)
        assertEquals(1_000L, stored.providerUpdatedAtMillis)
        assertEquals(2_000L, stored.fetchedAtMillis)
    }

    @Test
    fun `a newer rate replaces the one before it`() = runTest {
        val dao = database.exchangeRateDao()
        dao.upsert(ExchangeRateEntity("USD", 0.0209, 1_000L, 2_000L))
        dao.upsert(ExchangeRateEntity("USD", 0.0212, 3_000L, 4_000L))

        val stored = dao.find("USD")!!
        assertEquals(0.0212, stored.perEgp, 0.00001)
        assertEquals(4_000L, stored.fetchedAtMillis)
    }
}
