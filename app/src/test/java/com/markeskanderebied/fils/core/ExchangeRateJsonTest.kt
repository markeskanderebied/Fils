package com.markeskanderebied.fils.core

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The provider's answer, read strictly enough that a bad one never becomes a rate. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ExchangeRateJsonTest {

    private val body = """
        {
          "date": "2026-12-31",
          "egp": { "egp": 1, "usd": 0.018590052, "eur": 0.017492526 }
        }
    """.trimIndent()

    @Test
    fun `reads the rate and the providers own date`() {
        val rate = ExchangeRateJson.parse(body, "USD", fetchedAtMillis = 42L)!!

        assertEquals("USD", rate.code)
        assertEquals(0.018590052, rate.perEgp, 0.0000001)
        // Midnight UTC on the day the provider named.
        assertEquals(1_798_675_200_000L, rate.providerUpdatedAtMillis)
        assertEquals(42L, rate.fetchedAtMillis)
    }

    @Test
    fun `a currency the answer does not carry is not a rate`() {
        assertNull(ExchangeRateJson.parse(body, "JPY", fetchedAtMillis = 42L))
    }

    @Test
    fun `an answer without a date is not a rate`() {
        assertNull(ExchangeRateJson.parse("""{"egp":{"usd":0.0186}}""", "USD", 42L))
    }

    @Test
    fun `a date that is not a day is not a rate`() {
        assertNull(ExchangeRateJson.parse("""{"date":"31/12/2026","egp":{"usd":0.0186}}""", "USD", 42L))
    }

    @Test
    fun `rubbish is not a rate`() {
        assertNull(ExchangeRateJson.parse("<html>not json</html>", "USD", 42L))
    }
}
