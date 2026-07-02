package com.myfinances.sources.db

import com.myfinances.sources.domain.IncomeSource
import com.myfinances.sources.repository.IncomeSourceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock

/**
 * Room-backed adapter for [IncomeSourceRepository], delegating to [IncomeSourceDao].
 *
 * Archiving is a soft delete: it sets `archivedAt` to the current instant rather than
 * removing the row, so ledger history that references an income source stays intact
 * after it is archived.
 */
class RoomIncomeSourceRepository(
    private val incomeSourceDao: IncomeSourceDao,
) : IncomeSourceRepository {

    override suspend fun create(source: IncomeSource) {
        incomeSourceDao.insert(source.toEntity())
    }

    override suspend fun update(source: IncomeSource) {
        incomeSourceDao.update(source.toEntity())
    }

    override suspend fun archive(id: String) {
        val existing = incomeSourceDao.getById(id) ?: return
        incomeSourceDao.update(existing.copy(archivedAt = Clock.System.now().toEpochMilliseconds()))
    }

    override suspend fun getById(id: String): IncomeSource? =
        incomeSourceDao.getById(id)?.toDomain()

    override fun getActive(): Flow<List<IncomeSource>> =
        incomeSourceDao.getActive().map { sources -> sources.map { it.toDomain() } }

    override fun getAll(): Flow<List<IncomeSource>> =
        incomeSourceDao.getAll().map { sources -> sources.map { it.toDomain() } }
}
