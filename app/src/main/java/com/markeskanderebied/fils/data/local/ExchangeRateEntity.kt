package com.markeskanderebied.fils.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** One row per currency: the last rate we saw, and the day the provider says it is from. */
@Entity(tableName = "exchange_rates")
data class ExchangeRateEntity(
    @PrimaryKey val code: String,
    val perEgp: Double,
    val providerUpdatedAtMillis: Long,
    val fetchedAtMillis: Long
)
