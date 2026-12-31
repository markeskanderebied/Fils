package com.markeskanderebied.fils.domain.usecase

import com.markeskanderebied.fils.domain.model.Currency
import com.markeskanderebied.fils.domain.rates.ExchangeRateSource
import com.markeskanderebied.fils.domain.repository.ExchangeRateRepository
import com.markeskanderebied.fils.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** What a refresh managed to do, so the screen can say whether the rate is fresh. */
enum class RateRefresh { UPDATED, KEPT_CACHED, NOT_NEEDED }

/**
 * Gets today's rate for the currency on screen, once a day. A failure is not an error
 * the user has to deal with: the cached rate stays, with the date the provider gave it,
 * and nothing on the screen waits for the network.
 */
class RefreshExchangeRatesUseCase @Inject constructor(
    private val settings: SettingsRepository,
    private val rates: ExchangeRateRepository,
    private val source: ExchangeRateSource
) {

    suspend operator fun invoke(now: Long = System.currentTimeMillis()): RateRefresh {
        val currency = settings.settings.first().currency
        if (currency == Currency.EGP) return RateRefresh.NOT_NEEDED
        val cached = rates.cached(currency.code)
        if (cached != null && now - cached.fetchedAtMillis < ONE_DAY_MILLIS) {
            return RateRefresh.KEPT_CACHED
        }
        return runCatching { source.fetch(currency.code) }
            .map { rate ->
                rates.store(rate)
                RateRefresh.UPDATED
            }
            .getOrElse { RateRefresh.KEPT_CACHED }
    }

    private companion object {
        const val ONE_DAY_MILLIS = 24L * 60L * 60L * 1_000L
    }
}
