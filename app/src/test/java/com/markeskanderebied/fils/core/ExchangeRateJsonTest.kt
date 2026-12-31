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
          "result": "success",
          "provider": "https://www.exchangerate-api.com",
          "time_last_update_unix": 1788134551,
          "time_last_update_utc": "Mon, 31 Aug 2026 00:02:31 +0000",
          "base_code": "EGP",
          "rates": { "EGP": 1, "USD": 0.0209, "EUR": 0.0181 }
        }
    """.trimIndent()

    @Test
    fun `reads the rate and the providers own date`() {
        val rate = ExchangeRateJson.parse(body, "USD", fetchedAtMillis = 42L)!!

        assertEquals("USD", rate.code)
        assertEquals(0.0209, rate.perEgp, 0.00001)
        assertEquals(1_788_134_551_000L, rate.providerUpdatedAtMillis)
        assertEquals(42L, rate.fetchedAtMillis)
    }

    @Test
    fun `a currency the answer does not carry is not a rate`() {
        assertNull(ExchangeRateJson.parse(body, "SAR", fetchedAtMillis = 42L))
    }

    @Test
    fun `an error answer is not a rate`() {
        assertNull(
            ExchangeRateJson.parse("""{"result":"error","error-type":"unsupported-code"}""", "USD", 42L)
        )
    }

    @Test
    fun `an answer without a provider date is not a rate`() {
        val noDate = """{"result":"success","rates":{"USD":0.0209}}"""

        assertNull(ExchangeRateJson.parse(noDate, "USD", 42L))
    }

    @Test
    fun `rubbish is not a rate`() {
        assertNull(ExchangeRateJson.parse("<html>not json</html>", "USD", 42L))
    }
}
