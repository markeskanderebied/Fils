package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.Currency
import com.markeskanderebied.fils.domain.model.ExchangeRate
import com.markeskanderebied.fils.domain.model.Settings
import com.markeskanderebied.fils.domain.usecase.RateRefresh
import com.markeskanderebied.fils.domain.usecase.RefreshExchangeRatesUseCase
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A rate is fetched once a day, and a failure never costs the one already on the device. */
class RefreshExchangeRatesUseCaseTest {

    private val rates = FakeExchangeRateRepository()
    private val source = FakeExchangeRateSource()
    private val settings = FakeSettingsRepository(Settings(currency = Currency.USD))

    private val refresh = RefreshExchangeRatesUseCase(settings, rates, source)

    private val now = 1_800_000_000_000L

    private fun rate(fetchedAt: Long) = ExchangeRate(
        code = "USD",
        perEgp = 0.021,
        providerUpdatedAtMillis = 1_799_000_000_000L,
        fetchedAtMillis = fetchedAt
    )

    @Test
    fun `pounds need no rate at all`() = runTest {
        val pounds = RefreshExchangeRatesUseCase(
            FakeSettingsRepository(Settings(currency = Currency.EGP)),
            rates,
            source
        )

        assertEquals(RateRefresh.NOT_NEEDED, pounds(now))
        assertTrue(source.fetched.isEmpty())
    }

    @Test
    fun `a currency with no cached rate is fetched and stored`() = runTest {
        source.answer = rate(fetchedAt = now)

        assertEquals(RateRefresh.UPDATED, refresh(now))
        assertEquals(listOf("USD"), source.fetched)
        assertEquals(0.021, rates.cached("USD")!!.perEgp, 0.0001)
    }

    @Test
    fun `a rate from today is not fetched again`() = runTest {
        source.answer = rate(fetchedAt = now)
        refresh(now)

        assertEquals(RateRefresh.KEPT_CACHED, refresh(now + 3_600_000L))
        assertEquals(1, source.fetched.size)
    }

    @Test
    fun `yesterdays rate is refreshed`() = runTest {
        source.answer = rate(fetchedAt = now)
        refresh(now)

        val tomorrow = now + 24L * 60L * 60L * 1_000L
        source.answer = rate(fetchedAt = tomorrow)
        assertEquals(RateRefresh.UPDATED, refresh(tomorrow))
        assertEquals(2, source.fetched.size)
    }

    @Test
    fun `a failed fetch keeps the rate that was already there`() = runTest {
        source.answer = rate(fetchedAt = now - 3L * 24L * 60L * 60L * 1_000L)
        refresh(now)

        val later = now + 5L * 24L * 60L * 60L * 1_000L
        source.failure = IOException("offline")
        assertEquals(RateRefresh.KEPT_CACHED, refresh(later))

        val cached = rates.cached("USD")!!
        assertEquals(0.021, cached.perEgp, 0.0001)
        assertEquals(now - 3L * 24L * 60L * 60L * 1_000L, cached.fetchedAtMillis)
    }

    @Test
    fun `a failed first fetch leaves nothing behind`() = runTest {
        source.failure = IOException("offline")

        assertEquals(RateRefresh.KEPT_CACHED, refresh(now))
        assertEquals(null, rates.cached("USD"))
    }
}
