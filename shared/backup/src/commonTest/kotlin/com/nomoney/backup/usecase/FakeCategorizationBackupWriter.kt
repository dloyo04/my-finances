package com.nomoney.backup.usecase

import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.repository.CategorizationBackupWriter

/** In-memory fake of [CategorizationBackupWriter] for backup-module unit tests. */
class FakeCategorizationBackupWriter : CategorizationBackupWriter {

    var categories: List<Category> = emptyList()
        private set
    var replaceAllCallCount: Int = 0
        private set

    override suspend fun replaceAll(categories: List<Category>) {
        this.categories = categories
        replaceAllCallCount++
    }
}
