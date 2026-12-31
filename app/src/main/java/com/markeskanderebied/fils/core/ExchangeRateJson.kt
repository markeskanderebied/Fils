package com.markeskanderebied.fils.core

import com.markeskanderebied.fils.domain.model.ExchangeRate
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import org.json.JSONObject

/**
 * Reads currency-api's answer: `{"date": "2026-12-31", "egp": {"usd": 0.0186, ...}}`,
 * where the numbers are how many of each currency one Egyptian pound buys and `date` is
 * the day those rates are for. Anything missing or unreadable comes back as null, so the
 * caller keeps whatever it already has instead of inventing a rate.
 */
object ExchangeRateJson {

    fun parse(body: String, code: String, fetchedAtMillis: Long): ExchangeRate? = runCatching {
        val root = JSONObject(body)
        val rates = root.optJSONObject(BASE) ?: return null
        val perEgp = rates.optDouble(code.lowercase(Locale.US), Double.NaN)
        if (perEgp.isNaN() || perEgp <= 0.0) return null
        val day = root.optString("date")
        val updatedAt = parseDate(day) ?: return null
        ExchangeRate(
            code = code,
            perEgp = perEgp,
            providerUpdatedAtMillis = updatedAt,
            fetchedAtMillis = fetchedAtMillis
        )
    }.getOrNull()

    /** The provider dates its rates by the day, so midnight UTC is the honest instant. */
    private fun parseDate(value: String): Long? {
        if (value.isBlank()) return null
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return runCatching { format.parse(value)?.time }.getOrNull()
    }

    private const val BASE = "egp"
}
