package com.nomoney.backup.service

import com.nomoney.backup.data.dto.BackupDocument
import com.nomoney.backup.data.mapper.toDomain
import com.nomoney.backup.domain.BackupValidationException
import com.nomoney.backup.domain.RestorePlan
import com.nomoney.backup.domain.UnsupportedBackupVersionException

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

        // a naive `.map { it.id }.toSet()` silently collapses two entities that share an id
        // down to one set entry — the bundle would then pass every reference check below and
        // only blow up later at a Room primary-key constraint mid-restore. Every id-bearing
        // collection is checked explicitly here, before any set is built, so a duplicate id
        // is rejected up front instead of surfacing as a confusing write-time crash.
        fun requireUniqueIds(ids: List<String>, entityName: String) {
            val seen = mutableSetOf<String>()
            for (id in ids) {
                if (!seen.add(id)) {
                    throw BackupValidationException("backup bundle contains duplicate $entityName id '$id'")
                }
            }
        }

        val accountIdList = document.ledger.accounts.map { it.id }
        val categoryIdList = document.categorization.categories.map { it.id }
        val incomeSourceIdList = document.sources.sources.map { it.id }
        val ledgerEntryIdList = document.ledger.entries.map { it.id }
        val recurringTemplateIdList = document.recurring.templates.map { it.id }
        val recurringOccurrenceIdList = document.recurring.occurrences.map { it.id }
        val savingsGoalIdList = document.goals.goals.map { it.id }
        val budgetIdList = document.budgets.budgets.map { it.id }
        val goalContributionIdList = document.goals.contributions.map { it.id }

        requireUniqueIds(accountIdList, "account")
        requireUniqueIds(categoryIdList, "category")
        requireUniqueIds(incomeSourceIdList, "income source")
        requireUniqueIds(ledgerEntryIdList, "ledger entry")
        requireUniqueIds(recurringTemplateIdList, "recurring template")
        requireUniqueIds(recurringOccurrenceIdList, "recurring occurrence")
        requireUniqueIds(savingsGoalIdList, "savings goal")
        requireUniqueIds(budgetIdList, "budget")
        requireUniqueIds(goalContributionIdList, "goal contribution")

        // the manifest's entityCounts is the producer's own claim about how many rows of
        // each kind it packed into the bundle; cross-checking it against what actually
        // decoded catches a tampered or buggy producer before any writer runs. A count
        // absent from the manifest is tolerated (older producers may not have stamped
        // every key) — only an explicit mismatch is rejected.
        val actualCounts = mapOf(
            "accounts" to accountIdList.size,
            "ledgerEntries" to ledgerEntryIdList.size,
            "categories" to categoryIdList.size,
            "incomeSources" to incomeSourceIdList.size,
            "recurringTemplates" to recurringTemplateIdList.size,
            "recurringOccurrences" to recurringOccurrenceIdList.size,
            "budgets" to budgetIdList.size,
            "savingsGoals" to savingsGoalIdList.size,
            "goalContributions" to goalContributionIdList.size,
        )
        actualCounts.forEach { (entityName, actualCount) ->
            val declaredCount = document.manifest.entityCounts[entityName] ?: return@forEach
            if (declaredCount != actualCount) {
                throw BackupValidationException(
                    "backup manifest declares $declaredCount '$entityName' but the bundle contains $actualCount",
                )
            }
        }

        val accountIds = accountIdList.toSet()
        val categoryIds = categoryIdList.toSet()
        val incomeSourceIds = incomeSourceIdList.toSet()
        val ledgerEntryIds = ledgerEntryIdList.toSet()
        val recurringTemplateIds = recurringTemplateIdList.toSet()
        val recurringOccurrenceIds = recurringOccurrenceIdList.toSet()
        val savingsGoalIds = savingsGoalIdList.toSet()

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
                profiles = document.ledger.profiles.map { it.toDomain() },
            )
        } catch (e: IllegalArgumentException) {
            // a DTO can carry a shape that passes every cross-reference check above but
            // still fails a domain entity's own init{} invariant (e.g. a blank name) —
            // that must never surface as a raw domain exception to a validation caller
            throw BackupValidationException("backup bundle failed domain validation: ${e.message}", e)
        }
    }
}
