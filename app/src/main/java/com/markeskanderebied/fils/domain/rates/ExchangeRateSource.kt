package com.markeskanderebied.fils.domain.rates

import com.markeskanderebied.fils.domain.model.ExchangeRate

/**
 * Where a rate comes from when there is a network. Throws when the network is down or
 * the answer makes no sense, so the caller can keep what it has instead of guessing.
 */
interface ExchangeRateSource {
    suspend fun fetch(code: String): ExchangeRate
}
