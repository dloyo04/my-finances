package com.myfinances.backup.usecase

import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.repository.CategorizationBackupWriter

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
