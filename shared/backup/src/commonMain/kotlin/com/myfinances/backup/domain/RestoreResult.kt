package com.myfinances.backup.domain

/**
 * The outcome of a [com.myfinances.backup.usecase.RestoreBackupUseCase] invocation, once
 * the bundle has passed decode and validation and at least the first writer has been
 * attempted.
 *
 * True cross-module atomicity is not possible here — the six capability modules each own
 * a separate SQLite database, so there is no single transaction that can span all of
 * them. Instead, [RestoreBackupUseCase] takes a full snapshot-before-restore safety
 * backup right before the first writer runs. If every writer succeeds, that safety
 * snapshot is discarded and [Success] is returned. If any writer throws, the use case
 * stops immediately — modules restored before the failure keep their new data, modules
 * not yet reached keep their pre-restore data — and returns [Failed], naming exactly
 * which module failed and handing back the safety snapshot so the caller has a concrete
 * recovery path (e.g. offer to restore the safety snapshot, or simply retry: every writer
 * performs a full idempotent replace, so re-running restore with the same bundle is safe
 * and will finish the job).
 *
 * A bundle that fails decode or validation never reaches a writer at all, so those
 * failures are not represented here — they are still reported as a thrown
 * [BackupValidationException], since nothing was ever touched and there is nothing to
 * recover from.
 */
sealed interface RestoreResult {

    /** Every one of the six module writers completed successfully. */
    data object Success : RestoreResult

    /**
     * A module writer threw while applying the restore. [failedModule] names which one
     * failed first (writers after it in the restore order were never attempted).
     * [safetySnapshot] is the portable backup bundle captured immediately before the
     * first writer ran, encoded exactly as [com.myfinances.backup.usecase.CreateBackupUseCase]
     * would produce it — the caller's concrete recovery path back to the pre-restore state.
     */
    data class Failed(
        val failedModule: RestoreModule,
        val cause: Throwable,
        val safetySnapshot: String,
    ) : RestoreResult
}

/** The six capability modules a restore writes to, in their dependency-safe write order. */
enum class RestoreModule {
    CATEGORIZATION,
    SOURCES,
    LEDGER,
    BUDGETS,
    RECURRING,
    GOALS,
}
