package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.ExchangeRate
import com.markeskanderebied.fils.domain.repository.ExchangeRateRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeExchangeRateRepository : ExchangeRateRepository {

    private val rates = MutableStateFlow<Map<String, ExchangeRate>>(emptyMap())

    override fun observe(code: String): Flow<ExchangeRate?> = rates.map { it[code] }

    override suspend fun cached(code: String): ExchangeRate? = rates.value[code]

    override suspend fun store(rate: ExchangeRate) {
        rates.value = rates.value + (rate.code to rate)
    }
}
