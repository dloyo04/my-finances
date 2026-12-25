package com.nomoney.sources.db

import com.nomoney.sources.domain.IncomeSource
import com.nomoney.sources.repository.SourcesBackupWriter

/**
 * Room-backed adapter for [SourcesBackupWriter].
 *
 * [replaceAll] delegates to [IncomeSourceWriteDao.replaceAll], which wipes every existing
 * income source and inserts the given ones in a single `@Transaction`.
 */
class RoomSourcesBackupWriter(
    private val incomeSourceWriteDao: IncomeSourceWriteDao,
) : SourcesBackupWriter {

    override suspend fun replaceAll(sources: List<IncomeSource>) {
        incomeSourceWriteDao.replaceAll(sources.map { it.toEntity() })
    }
}
