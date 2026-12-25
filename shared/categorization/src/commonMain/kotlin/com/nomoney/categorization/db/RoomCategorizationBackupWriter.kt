package com.nomoney.categorization.db

import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.repository.CategorizationBackupWriter

/**
 * Room-backed adapter for [CategorizationBackupWriter].
 *
 * [replaceAll] delegates to [CategoryWriteDao.replaceAll], which wipes every existing
 * category and inserts the given ones in a single `@Transaction`.
 */
class RoomCategorizationBackupWriter(
    private val categoryWriteDao: CategoryWriteDao,
) : CategorizationBackupWriter {

    override suspend fun replaceAll(categories: List<Category>) {
        categoryWriteDao.replaceAll(categories.map { it.toEntity() })
    }
}
