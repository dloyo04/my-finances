package com.myfinances.backup.usecase

import com.myfinances.backup.service.BackupCodec
import com.myfinances.backup.service.BackupValidationService
import com.myfinances.budgets.repository.BudgetsBackupWriter
import com.myfinances.categorization.repository.CategorizationBackupWriter
import com.myfinances.goals.repository.GoalsBackupWriter
import com.myfinances.ledger.repository.LedgerBackupWriter
import com.myfinances.recurring.repository.RecurringBackupWriter
import com.myfinances.sources.repository.SourcesBackupWriter

/**
 * I/O wrapper use case that restores a backup bundle: the only place in the backup module
 * (besides [CreateBackupUseCase]) that touches a repository/writer port directly.
 *
 * Runs a validate-then-apply pipeline so a bad or incompatible bundle never touches the
 * database: [BackupCodec.decode] parses the JSON first (throws on malformed input,
 * aborting before anything is touched), then [BackupValidationService.validate] checks the
 * manifest's format version and every cross-reference inside the bundle (throws
 * [com.myfinances.backup.domain.BackupValidationException] on any failure, aborting with
 * zero writes). Only once validation succeeds are the per-module
 * [replaceAll][LedgerBackupWriter.replaceAll]-style writer ports called, in the
 * dependency-safe order documented on [com.myfinances.backup.domain.RestorePlan]. Each
 * writer performs its own full-replace as a single atomic transaction, but each module's
 * database is a separate transaction — a crash partway through a restore can leave some
 * modules already replaced and others still holding their pre-restore data; re-running the
 * restore with the same bundle is safe and will finish the job.
 */
class RestoreBackupUseCase(
    private val validationService: BackupValidationService,
    private val ledgerBackupWriter: LedgerBackupWriter,
    private val categorizationBackupWriter: CategorizationBackupWriter,
    private val sourcesBackupWriter: SourcesBackupWriter,
    private val recurringBackupWriter: RecurringBackupWriter,
    private val budgetsBackupWriter: BudgetsBackupWriter,
    private val goalsBackupWriter: GoalsBackupWriter,
) {

    suspend operator fun invoke(json: String) {
        val document = BackupCodec.decode(json)
        val plan = validationService.validate(document)

        categorizationBackupWriter.replaceAll(plan.categories)
        sourcesBackupWriter.replaceAll(plan.incomeSources)
        ledgerBackupWriter.replaceAll(plan.accounts, plan.ledgerEntries)
        budgetsBackupWriter.replaceAll(plan.budgets)
        recurringBackupWriter.replaceAll(plan.recurringTemplates, plan.recurringOccurrences)
        goalsBackupWriter.replaceAll(plan.savingsGoals, plan.goalContributions)
    }
}
