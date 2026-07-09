package com.myfinances.recurring.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

/**
 * Room data access object providing an atomic full-replace write across
 * [RecurringTemplateEntity] and [RecurringOccurrenceEntity].
 *
 * [replaceAll] is used only when restoring a backup: it wipes every existing template and
 * occurrence and inserts the given ones in a single `@Transaction`, so a failure on any one
 * insert rolls back the whole write (including the wipe). Occurrences are deleted before
 * templates, and templates are inserted before occurrences, since `template_id` is not an
 * enforced Room foreign key here but still a logical reference.
 *
 * This is a deliberate, narrow exception to the project's soft-delete convention for
 * recurring templates and occurrences: it applies ONLY to restoring a backup, never to
 * normal user-facing deletion (templates are still cancelled via [RecurringTemplateDao],
 * never hard-deleted, everywhere else). A restore replaces the entire local recurring data
 * set with the backup's content in one atomic transaction, so there is no partial state
 * left dangling for history to resolve against.
 */
@Dao
abstract class RecurringWriteDao {

    @Query("DELETE FROM recurring_occurrences")
    abstract suspend fun deleteAllOccurrences()

    @Query("DELETE FROM recurring_templates")
    abstract suspend fun deleteAllTemplates()

    @Insert
    abstract suspend fun insertTemplates(templates: List<RecurringTemplateEntity>)

    @Insert
    abstract suspend fun insertOccurrences(occurrences: List<RecurringOccurrenceEntity>)

    @Transaction
    open suspend fun replaceAll(
        templates: List<RecurringTemplateEntity>,
        occurrences: List<RecurringOccurrenceEntity>,
    ) {
        deleteAllOccurrences()
        deleteAllTemplates()
        if (templates.isNotEmpty()) {
            insertTemplates(templates)
        }
        if (occurrences.isNotEmpty()) {
            insertOccurrences(occurrences)
        }
    }
}
