package com.nomoney.backup.usecase

import com.nomoney.backup.domain.BackupSnapshot
import com.nomoney.backup.service.BackupCodec
import com.nomoney.backup.service.BackupExportService
import com.nomoney.budgets.repository.BudgetRepository
import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.goals.repository.GoalContributionRepository
import com.nomoney.goals.repository.SavingsGoalRepository
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.recurring.repository.RecurringOccurrenceRepository
import com.nomoney.recurring.repository.RecurringTemplateRepository
import com.nomoney.sources.repository.IncomeSourceRepository
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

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
    private val exportService: BackupExportService,
    private val appVersion: String,
    private val clock: Clock,
) {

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
