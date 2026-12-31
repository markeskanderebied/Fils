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
 * Rates from open.er-api.com, which needs no key. EGP is the base because every expense
 * the app stores is in Egyptian pounds, so one request answers for every currency the
 * settings offer. Anything other than a clean 200 with a readable body throws: the
 * caller's job is to keep the cached rate, not to invent one.
 */
class HttpExchangeRateSource @Inject constructor() : ExchangeRateSource {

    override suspend fun fetch(code: String): ExchangeRate = withContext(Dispatchers.IO) {
        val connection = (URL(URL_TEMPLATE).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MILLIS
            readTimeout = TIMEOUT_MILLIS
            setRequestProperty("Accept", "application/json")
        }
        try {
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) throw IOException("Rates answered $status")
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            ExchangeRateJson.parse(body, code, System.currentTimeMillis())
                ?: throw IOException("Rates did not include $code")
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val URL_TEMPLATE = "https://open.er-api.com/v6/latest/EGP"
        const val TIMEOUT_MILLIS = 10_000
    }
}
