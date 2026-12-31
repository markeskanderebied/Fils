package com.markeskanderebied.fils.data.repository

import com.markeskanderebied.fils.data.local.ExchangeRateDao
import com.markeskanderebied.fils.data.local.ExchangeRateEntity
import com.markeskanderebied.fils.domain.model.ExchangeRate
import com.markeskanderebied.fils.domain.repository.ExchangeRateRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ExchangeRateRepositoryImpl @Inject constructor(
    private val dao: ExchangeRateDao
) : ExchangeRateRepository {

    override fun observe(code: String): Flow<ExchangeRate?> =
        dao.observe(code).map { it?.toDomain() }

    override suspend fun cached(code: String): ExchangeRate? = dao.find(code)?.toDomain()

    override suspend fun store(rate: ExchangeRate) = dao.upsert(rate.toEntity())

    private fun ExchangeRateEntity.toDomain() = ExchangeRate(
        code = code,
        perEgp = perEgp,
        providerUpdatedAtMillis = providerUpdatedAtMillis,
        fetchedAtMillis = fetchedAtMillis
    )

    private fun ExchangeRate.toEntity() = ExchangeRateEntity(
        code = code,
        perEgp = perEgp,
        providerUpdatedAtMillis = providerUpdatedAtMillis,
        fetchedAtMillis = fetchedAtMillis
    )
}
