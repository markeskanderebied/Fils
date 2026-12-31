package com.markeskanderebied.fils.domain.model

/**
 * How many of [code] one Egyptian pound buys, as published by the rate provider, and
 * the day the provider says those rates are from. The fetch time is kept separately:
 * a rate that is a week old is still usable, but the screen has to say so, and it can
 * only say so honestly if it knows which date came from where.
 */
data class ExchangeRate(
    val code: String,
    val perEgp: Double,
    val providerUpdatedAtMillis: Long,
    val fetchedAtMillis: Long
)
