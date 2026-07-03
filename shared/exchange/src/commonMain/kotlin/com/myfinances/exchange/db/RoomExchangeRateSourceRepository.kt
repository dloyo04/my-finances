package com.myfinances.exchange.db

import com.myfinances.exchange.domain.ExchangeRateSource
import com.myfinances.exchange.repository.ExchangeRateSourceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/**
 * Room-backed adapter for [ExchangeRateSourceRepository], delegating to [ExchangeRateSourceDao].
 *
 * Archiving is a soft delete: it sets `archivedAt` to today's date rather than removing
 * the row, so ledger/quote history that references a source stays intact after it is
 * archived.
 */
class RoomExchangeRateSourceRepository(
    private val exchangeRateSourceDao: ExchangeRateSourceDao,
) : ExchangeRateSourceRepository {

    override suspend fun create(source: ExchangeRateSource) {
        exchangeRateSourceDao.insert(source.toEntity())
    }

    override suspend fun createAll(sources: List<ExchangeRateSource>) {
        exchangeRateSourceDao.insertAll(sources.map { it.toEntity() })
    }

    override suspend fun update(source: ExchangeRateSource) {
        exchangeRateSourceDao.update(source.toEntity())
    }

    override suspend fun archive(id: String) {
        val existing = exchangeRateSourceDao.getById(id) ?: return
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        exchangeRateSourceDao.update(existing.copy(archivedAt = today.toString()))
    }

    override suspend fun getById(id: String): ExchangeRateSource? =
        exchangeRateSourceDao.getById(id)?.toDomain()

    override fun getActive(): Flow<List<ExchangeRateSource>> =
        exchangeRateSourceDao.getActive().map { sources -> sources.map { it.toDomain() } }

    override fun getAll(): Flow<List<ExchangeRateSource>> =
        exchangeRateSourceDao.getAll().map { sources -> sources.map { it.toDomain() } }
}
