package com.nomoney.backup.usecase

import com.nomoney.recurring.domain.RecurringOccurrence
import com.nomoney.recurring.domain.RecurringTemplate
import com.nomoney.recurring.repository.RecurringBackupWriter

/** In-memory fake of [RecurringBackupWriter] for backup-module unit tests. */
class FakeRecurringBackupWriter : RecurringBackupWriter {

    var templates: List<RecurringTemplate> = emptyList()
        private set
    var occurrences: List<RecurringOccurrence> = emptyList()
        private set
    var replaceAllCallCount: Int = 0
        private set

    override suspend fun replaceAll(templates: List<RecurringTemplate>, occurrences: List<RecurringOccurrence>) {
        this.templates = templates
        this.occurrences = occurrences
        replaceAllCallCount++
    }
}
