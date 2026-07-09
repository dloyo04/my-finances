package com.myfinances.recurring.db

import com.myfinances.recurring.domain.RecurringOccurrence
import com.myfinances.recurring.domain.RecurringTemplate
import com.myfinances.recurring.repository.RecurringBackupWriter

/**
 * Room-backed adapter for [RecurringBackupWriter].
 *
 * [replaceAll] delegates to [RecurringWriteDao.replaceAll], which wipes every existing
 * template and occurrence and inserts the given ones in a single `@Transaction`.
 */
class RoomRecurringBackupWriter(
    private val recurringWriteDao: RecurringWriteDao,
) : RecurringBackupWriter {

    override suspend fun replaceAll(templates: List<RecurringTemplate>, occurrences: List<RecurringOccurrence>) {
        recurringWriteDao.replaceAll(
            templates = templates.map { it.toEntity() },
            occurrences = occurrences.map { it.toEntity() },
        )
    }
}
