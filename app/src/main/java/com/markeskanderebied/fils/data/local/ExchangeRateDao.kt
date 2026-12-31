package com.markeskanderebied.fils.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ExchangeRateDao {

    @Query("SELECT * FROM exchange_rates WHERE code = :code")
    fun observe(code: String): Flow<ExchangeRateEntity?>

    @Query("SELECT * FROM exchange_rates WHERE code = :code")
    suspend fun find(code: String): ExchangeRateEntity?

    /** The newest rate for a currency replaces the one before it. */
    @Upsert
    suspend fun upsert(entity: ExchangeRateEntity)
}
