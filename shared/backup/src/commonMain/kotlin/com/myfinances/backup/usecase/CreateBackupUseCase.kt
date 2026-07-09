package com.myfinances.backup.usecase

import com.myfinances.backup.domain.BackupSnapshot
import com.myfinances.backup.service.BackupCodec
import com.myfinances.backup.service.BackupExportService
import com.myfinances.budgets.repository.BudgetRepository
import com.myfinances.categorization.repository.CategoryRepository
import com.myfinances.goals.repository.GoalContributionRepository
import com.myfinances.goals.repository.SavingsGoalRepository
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.recurring.repository.RecurringOccurrenceRepository
import com.myfinances.recurring.repository.RecurringTemplateRepository
import com.myfinances.sources.repository.IncomeSourceRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock

/**
 * I/O wrapper use case that assembles a portable backup bundle: the only place in the
 * backup module (besides [RestoreBackupUseCase]) that touches a repository port directly.
 *
 * Reads every in-scope repository's [getAll][AccountRepository.getAll]-style stream
 * (including archived rows — a backup must be a full snapshot, not just the active set),
 * assembles them into a [BackupSnapshot], hands that to the pure [BackupExportService],
 * and serializes the result with [BackupCodec]. Returns the encoded JSON string; actual
 * file/storage I/O, the file picker, and any encryption wrapping are deliberately left to
 * a future platform-specific adapter — this use case only ever produces or consumes a
 * plain string.
 */
class CreateBackupUseCase(
    private val accountRepository: AccountRepository,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val categoryRepository: CategoryRepository,
    private val incomeSourceRepository: IncomeSourceRepository,
    private val recurringTemplateRepository: RecurringTemplateRepository,
    private val recurringOccurrenceRepository: RecurringOccurrenceRepository,
    private val budgetRepository: BudgetRepository,
    private val savingsGoalRepository: SavingsGoalRepository,
    private val goalContributionRepository: GoalContributionRepository,
    private val appVersion: String,
    private val clock: Clock,
) {

    private val exportService = BackupExportService()

    suspend operator fun invoke(): String {
        val snapshot = BackupSnapshot(
            accounts = accountRepository.getAll().first(),
            ledgerEntries = ledgerEntryRepository.getAll().first(),
            categories = categoryRepository.getAll().first(),
            incomeSources = incomeSourceRepository.getAll().first(),
            recurringTemplates = recurringTemplateRepository.getAll().first(),
            recurringOccurrences = recurringOccurrenceRepository.getAll().first(),
            budgets = budgetRepository.getAll().first(),
            savingsGoals = savingsGoalRepository.getAll().first(),
            goalContributions = goalContributionRepository.getAll().first(),
        )
        val document = exportService.export(snapshot, appVersion, clock.now())
        return BackupCodec.encode(document)
    }
}
