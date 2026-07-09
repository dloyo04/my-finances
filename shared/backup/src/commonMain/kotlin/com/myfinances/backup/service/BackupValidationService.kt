package com.myfinances.backup.service

import com.myfinances.backup.data.dto.BackupDocument
import com.myfinances.backup.data.mapper.toDomain
import com.myfinances.backup.domain.BackupValidationException
import com.myfinances.backup.domain.RestorePlan
import com.myfinances.backup.domain.UnsupportedBackupVersionException

/**
 * Checks a decoded [BackupDocument] before any of it is trusted enough to write back to
 * the app's repositories: the manifest's format version must be one this build knows how
 * to restore, and every cross-reference between payload sections must resolve to a row
 * that actually exists elsewhere in the same bundle. Pure — no repository access, so a
 * bundle produced on a different device with different data validates the same way here.
 */
class BackupValidationService {

    private companion object {
        val SUPPORTED_FORMAT_VERSIONS = setOf(1)
    }

    fun validate(document: BackupDocument): RestorePlan {
        if (document.manifest.backupFormatVersion !in SUPPORTED_FORMAT_VERSIONS) {
            throw UnsupportedBackupVersionException(document.manifest.backupFormatVersion)
        }

        val accountIds = document.ledger.accounts.map { it.id }.toSet()
        val categoryIds = document.categorization.categories.map { it.id }.toSet()
        val incomeSourceIds = document.sources.sources.map { it.id }.toSet()
        val ledgerEntryIds = document.ledger.entries.map { it.id }.toSet()
        val recurringTemplateIds = document.recurring.templates.map { it.id }.toSet()
        val recurringOccurrenceIds = document.recurring.occurrences.map { it.id }.toSet()
        val savingsGoalIds = document.goals.goals.map { it.id }.toSet()

        fun requireReference(exists: Boolean, message: () -> String) {
            if (!exists) throw BackupValidationException(message())
        }

        document.ledger.entries.forEach { entry ->
            entry.postings.forEach { posting ->
                requireReference(posting.accountId in accountIds) {
                    "ledger entry '${entry.id}' references unknown account '${posting.accountId}'"
                }
            }
            entry.categoryAllocations.forEach { allocation ->
                requireReference(allocation.categoryId in categoryIds) {
                    "ledger entry '${entry.id}' references unknown category '${allocation.categoryId}' in its category allocations"
                }
            }
            entry.categoryId?.let { categoryId ->
                requireReference(categoryId in categoryIds) {
                    "ledger entry '${entry.id}' references unknown category '$categoryId'"
                }
            }
            entry.incomeSourceId?.let { incomeSourceId ->
                requireReference(incomeSourceId in incomeSourceIds) {
                    "ledger entry '${entry.id}' references unknown income source '$incomeSourceId'"
                }
            }
            entry.recurringOccurrenceId?.let { occurrenceId ->
                requireReference(occurrenceId in recurringOccurrenceIds) {
                    "ledger entry '${entry.id}' references unknown recurring occurrence '$occurrenceId'"
                }
            }
        }

        document.categorization.categories.forEach { category ->
            category.parentId?.let { parentId ->
                requireReference(parentId in categoryIds) {
                    "category '${category.id}' references unknown parent category '$parentId'"
                }
            }
        }

        document.budgets.budgets.forEach { budget ->
            requireReference(budget.categoryId in categoryIds) {
                "budget '${budget.id}' references unknown category '${budget.categoryId}'"
            }
        }

        document.recurring.templates.forEach { template ->
            template.categoryId?.let { categoryId ->
                requireReference(categoryId in categoryIds) {
                    "recurring template '${template.id}' references unknown category '$categoryId'"
                }
            }
            template.sourceId?.let { sourceId ->
                requireReference(sourceId in accountIds) {
                    "recurring template '${template.id}' references unknown source account '$sourceId'"
                }
            }
            template.destinationId?.let { destinationId ->
                requireReference(destinationId in accountIds) {
                    "recurring template '${template.id}' references unknown destination account '$destinationId'"
                }
            }
        }

        document.recurring.occurrences.forEach { occurrence ->
            requireReference(occurrence.templateId in recurringTemplateIds) {
                "recurring occurrence '${occurrence.id}' references unknown template '${occurrence.templateId}'"
            }
            occurrence.generatedEntryId?.let { generatedEntryId ->
                requireReference(generatedEntryId in ledgerEntryIds) {
                    "recurring occurrence '${occurrence.id}' references unknown ledger entry '$generatedEntryId'"
                }
            }
        }

        document.goals.goals.forEach { goal ->
            goal.accountId?.let { accountId ->
                requireReference(accountId in accountIds) {
                    "savings goal '${goal.id}' references unknown account '$accountId'"
                }
            }
        }

        document.goals.contributions.forEach { contribution ->
            requireReference(contribution.goalId in savingsGoalIds) {
                "goal contribution '${contribution.id}' references unknown savings goal '${contribution.goalId}'"
            }
            contribution.relatedTransactionId?.let { relatedTransactionId ->
                requireReference(relatedTransactionId in ledgerEntryIds) {
                    "goal contribution '${contribution.id}' references unknown ledger entry '$relatedTransactionId'"
                }
            }
        }

        return try {
            RestorePlan(
                categories = document.categorization.categories.map { it.toDomain() },
                incomeSources = document.sources.sources.map { it.toDomain() },
                accounts = document.ledger.accounts.map { it.toDomain() },
                ledgerEntries = document.ledger.entries.map { it.toDomain() },
                budgets = document.budgets.budgets.map { it.toDomain() },
                recurringTemplates = document.recurring.templates.map { it.toDomain() },
                recurringOccurrences = document.recurring.occurrences.map { it.toDomain() },
                savingsGoals = document.goals.goals.map { it.toDomain() },
                goalContributions = document.goals.contributions.map { it.toDomain() },
            )
        } catch (e: IllegalArgumentException) {
            // a DTO can carry a shape that passes every cross-reference check above but
            // still fails a domain entity's own init{} invariant (e.g. a blank name) —
            // that must never surface as a raw domain exception to a validation caller
            throw BackupValidationException("backup bundle failed domain validation: ${e.message}", e)
        }
    }
}
