package com.markeskanderebied.fils.data.rates

import com.markeskanderebied.fils.core.ExchangeRateJson
import com.markeskanderebied.fils.domain.model.ExchangeRate
import com.markeskanderebied.fils.domain.rates.ExchangeRateSource
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Rates from currency-api, which needs no key and dates every answer. Two hosts serve
 * the same JSON, so one being unreachable is not the end of the rate: the primary is
 * tried first and the mirror after it. Anything other than a clean 200 with a readable
 * body throws, and the caller keeps the rate it already has.
 */
class HttpExchangeRateSource @Inject constructor() : ExchangeRateSource {

    override suspend fun fetch(code: String): ExchangeRate = withContext(Dispatchers.IO) {
        var lastFailure: IOException? = null
        HOSTS.forEach { host ->
            try {
                return@withContext read(host, code)
            } catch (failure: IOException) {
                lastFailure = failure
            }
        }
        throw lastFailure ?: IOException("No rate host answered")
    }

    private fun read(host: String, code: String): ExchangeRate {
        val connection = (URL(host).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MILLIS
            readTimeout = TIMEOUT_MILLIS
            setRequestProperty("Accept", "application/json")
        }
        try {
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) throw IOException("Rates answered $status")
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            return ExchangeRateJson.parse(body, code, System.currentTimeMillis())
                ?: throw IOException("Rates did not include $code")
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        /** The provider's own host first, its mirror on jsDelivr second. */
        val HOSTS = listOf(
            "https://latest.currency-api.pages.dev/v1/currencies/egp.json",
            "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/egp.json"
        )
        const val TIMEOUT_MILLIS = 10_000
    }
}
