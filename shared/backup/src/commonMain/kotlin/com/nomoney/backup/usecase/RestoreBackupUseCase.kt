package com.nomoney.backup.usecase

import com.nomoney.backup.domain.RestoreModule
import com.nomoney.backup.domain.RestoreResult
import com.nomoney.backup.service.BackupCodec
import com.nomoney.backup.service.BackupValidationService
import com.nomoney.budgets.repository.BudgetsBackupWriter
import com.nomoney.categorization.repository.CategorizationBackupWriter
import com.nomoney.goals.repository.GoalsBackupWriter
import com.nomoney.ledger.repository.LedgerBackupWriter
import com.nomoney.recurring.repository.RecurringBackupWriter
import com.nomoney.sources.repository.SourcesBackupWriter
import kotlinx.coroutines.CancellationException

/**
 * I/O wrapper use case that restores a backup bundle: the only place in the backup module
 * (besides [CreateBackupUseCase]) that touches a repository/writer port directly.
 *
 * Runs a validate-then-apply pipeline so a bad or incompatible bundle never touches the
 * database: [BackupCodec.decode] parses the JSON first (throws
 * [com.nomoney.backup.domain.BackupValidationException] on malformed input, aborting
 * before anything is touched), then [BackupValidationService.validate] checks the
 * manifest's format version and every cross-reference inside the bundle (throws the same
 * exception type on any failure, aborting with zero writes).
 *
 * True cross-module atomicity is impossible here — the six capability modules each own a
 * separate SQLite database, so there is no single transaction spanning all of them.
 * Instead this use case follows a snapshot-before-restore strategy: once validation
 * succeeds, it takes a full safety backup of the CURRENT (pre-restore) state via
 * [createBackupUseCase] before touching any writer. The per-module
 * [replaceAll][LedgerBackupWriter.replaceAll]-style writer ports are then called in the
 * dependency-safe order documented on [com.nomoney.backup.domain.RestorePlan]. If every
 * writer succeeds, the safety snapshot is discarded and [RestoreResult.Success] is
 * returned. If a writer throws, the restore stops immediately and
 * [RestoreResult.Failed] is returned, naming the module that failed and carrying the
 * safety snapshot as the caller's concrete recovery path. Each writer performs its own
 * full-replace as a single atomic transaction and is idempotent, so re-running restore
 * with the same bundle after a failure is safe and will finish the job.
 */
class RestoreBackupUseCase(
    private val validationService: BackupValidationService,
    private val createBackupUseCase: CreateBackupUseCase,
    private val ledgerBackupWriter: LedgerBackupWriter,
    private val categorizationBackupWriter: CategorizationBackupWriter,
    private val sourcesBackupWriter: SourcesBackupWriter,
    private val recurringBackupWriter: RecurringBackupWriter,
    private val budgetsBackupWriter: BudgetsBackupWriter,
    private val goalsBackupWriter: GoalsBackupWriter,
) {

    suspend operator fun invoke(json: String): RestoreResult {
        val document = BackupCodec.decode(json)
        val plan = validationService.validate(document)

        // deliberately left unguarded: if capturing the safety snapshot itself fails, there
        // is no recovery path to hand back, so that failure propagates as a thrown
        // exception rather than a RestoreResult.Failed — restore must not proceed without one
        val safetySnapshot = createBackupUseCase()

        val writeSteps: List<Pair<RestoreModule, suspend () -> Unit>> = listOf(
            RestoreModule.CATEGORIZATION to { categorizationBackupWriter.replaceAll(plan.categories) },
            RestoreModule.SOURCES to { sourcesBackupWriter.replaceAll(plan.incomeSources) },
            RestoreModule.LEDGER to { ledgerBackupWriter.replaceAll(plan.accounts, plan.ledgerEntries) },
            RestoreModule.BUDGETS to { budgetsBackupWriter.replaceAll(plan.budgets) },
            RestoreModule.RECURRING to {
                recurringBackupWriter.replaceAll(plan.recurringTemplates, plan.recurringOccurrences)
            },
            RestoreModule.GOALS to { goalsBackupWriter.replaceAll(plan.savingsGoals, plan.goalContributions) },
        )

        for ((module, write) in writeSteps) {
            try {
                write()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return RestoreResult.Failed(failedModule = module, cause = e, safetySnapshot = safetySnapshot)
            }
        }

        return RestoreResult.Success
    }
}
