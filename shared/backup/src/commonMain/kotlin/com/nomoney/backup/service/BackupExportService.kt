package com.nomoney.backup.service

import com.nomoney.backup.data.dto.BACKUP_FORMAT_VERSION
import com.nomoney.backup.data.dto.BackupDocument
import com.nomoney.backup.data.dto.BackupManifest
import com.nomoney.backup.data.dto.BudgetsPayload
import com.nomoney.backup.data.dto.CategorizationPayload
import com.nomoney.backup.data.dto.GoalsPayload
import com.nomoney.backup.data.dto.LedgerPayload
import com.nomoney.backup.data.dto.RecurringPayload
import com.nomoney.backup.data.dto.SourcesPayload
import com.nomoney.backup.data.mapper.toDto
import com.nomoney.backup.domain.BackupSnapshot
import kotlin.time.Instant

/**
 * Assembles a [BackupSnapshot] — the domain objects gathered from every in-scope module —
 * into the single, atomic [BackupDocument] bundle. Pure and I/O-free, mirroring the
 * `ReportExportService` shape: this class never touches a repository, a file, or the
 * clock. Callers supply [appVersion] and [createdAt] so the manifest stays reproducible
 * and testable.
 */
class BackupExportService {

    fun export(snapshot: BackupSnapshot, appVersion: String, createdAt: Instant): BackupDocument {
        val manifest = BackupManifest(
            backupFormatVersion = BACKUP_FORMAT_VERSION,
            appVersion = appVersion,
            createdAt = createdAt,
            entityCounts = mapOf(
                "accounts" to snapshot.accounts.size,
                "ledgerEntries" to snapshot.ledgerEntries.size,
                "categories" to snapshot.categories.size,
                "incomeSources" to snapshot.incomeSources.size,
                "recurringTemplates" to snapshot.recurringTemplates.size,
                "recurringOccurrences" to snapshot.recurringOccurrences.size,
                "budgets" to snapshot.budgets.size,
                "savingsGoals" to snapshot.savingsGoals.size,
                "goalContributions" to snapshot.goalContributions.size,
                "debtCommitments" to snapshot.debtCommitments.size,
                "debtMovements" to snapshot.debtMovements.size,
            ),
        )

        return BackupDocument(
            manifest = manifest,
            ledger = LedgerPayload(
                accounts = snapshot.accounts.map { it.toDto() },
                entries = snapshot.ledgerEntries.map { it.toDto() },
                profiles = snapshot.profiles.map { it.toDto() },
                debtCommitments = snapshot.debtCommitments.map { it.toDto() },
                debtMovements = snapshot.debtMovements.map { it.toDto() },
            ),
            categorization = CategorizationPayload(
                categories = snapshot.categories.map { it.toDto() },
            ),
            sources = SourcesPayload(
                sources = snapshot.incomeSources.map { it.toDto() },
            ),
            recurring = RecurringPayload(
                templates = snapshot.recurringTemplates.map { it.toDto() },
                occurrences = snapshot.recurringOccurrences.map { it.toDto() },
            ),
            budgets = BudgetsPayload(
                budgets = snapshot.budgets.map { it.toDto() },
            ),
            goals = GoalsPayload(
                goals = snapshot.savingsGoals.map { it.toDto() },
                contributions = snapshot.goalContributions.map { it.toDto() },
            ),
        )
    }
}
