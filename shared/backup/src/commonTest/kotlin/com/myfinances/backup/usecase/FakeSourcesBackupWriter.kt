package com.myfinances.backup.usecase

import com.myfinances.sources.domain.IncomeSource
import com.myfinances.sources.repository.SourcesBackupWriter

/** In-memory fake of [SourcesBackupWriter] for backup-module unit tests. */
class FakeSourcesBackupWriter : SourcesBackupWriter {

    var sources: List<IncomeSource> = emptyList()
        private set
    var replaceAllCallCount: Int = 0
        private set

    override suspend fun replaceAll(sources: List<IncomeSource>) {
        this.sources = sources
        replaceAllCallCount++
    }
}
