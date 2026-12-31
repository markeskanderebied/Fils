package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.ExchangeRate
import com.markeskanderebied.fils.domain.rates.ExchangeRateSource
import java.io.IOException

/** A source that answers with whatever the test says, or throws when the network is down. */
class FakeExchangeRateSource : ExchangeRateSource {

    var answer: ExchangeRate? = null
    var failure: IOException? = null
    var fetched = mutableListOf<String>()

    override suspend fun fetch(code: String): ExchangeRate {
        fetched += code
        failure?.let { throw it }
        return answer ?: throw IOException("no answer")
    }
}
