package com.markeskanderebied.fils.domain.repository

import com.markeskanderebied.fils.domain.model.ExchangeRate
import kotlinx.coroutines.flow.Flow

/** The last rate the app managed to get, kept on the device so it works offline. */
interface ExchangeRateRepository {
    fun observe(code: String): Flow<ExchangeRate?>
    suspend fun cached(code: String): ExchangeRate?
    suspend fun store(rate: ExchangeRate)
}
