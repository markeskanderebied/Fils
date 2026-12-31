package com.markeskanderebied.fils.core

import com.markeskanderebied.fils.domain.model.ExchangeRate
import org.json.JSONObject

/**
 * Reads open.er-api.com's answer: `rates` holds how many of each currency one Egyptian
 * pound buys, and `time_last_update_unix` is the provider's own date for those rates.
 * Anything missing or unreadable comes back as null, so the caller keeps its cache.
 */
object ExchangeRateJson {

    fun parse(body: String, code: String, fetchedAtMillis: Long): ExchangeRate? = runCatching {
        val root = JSONObject(body)
        if (root.optString("result") != "success") return null
        val rates = root.optJSONObject("rates") ?: return null
        val perEgp = rates.optDouble(code, Double.NaN)
        if (perEgp.isNaN() || perEgp <= 0.0) return null
        val updatedSeconds = root.optLong("time_last_update_unix", 0L)
        if (updatedSeconds <= 0L) return null
        ExchangeRate(
            code = code,
            perEgp = perEgp,
            providerUpdatedAtMillis = updatedSeconds * 1_000L,
            fetchedAtMillis = fetchedAtMillis
        )
    }.getOrNull()
}
