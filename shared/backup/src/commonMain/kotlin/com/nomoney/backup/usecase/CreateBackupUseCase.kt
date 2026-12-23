package com.nomoney.backup.usecase

import com.nomoney.backup.domain.BackupSnapshot
import com.nomoney.backup.service.BackupCodec
import com.nomoney.backup.service.BackupExportService
import com.nomoney.budgets.repository.BudgetRepository
import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.goals.repository.GoalContributionRepository
import com.nomoney.goals.repository.SavingsGoalRepository
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.ledger.repository.ProfileRepository
import com.nomoney.ledger.repository.StoredDebtCommitment
import com.nomoney.recurring.repository.RecurringOccurrenceRepository
import com.nomoney.recurring.repository.RecurringTemplateRepository
import com.nomoney.sources.repository.IncomeSourceRepository
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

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
    private val profileRepository: ProfileRepository? = null,
    private val readDebts: suspend () -> Pair<List<StoredDebtCommitment>, List<DebtMovement>> = {
        emptyList<StoredDebtCommitment>() to emptyList()
    },
) {

    suspend operator fun invoke(): String {
        val (debtCommitments, debtMovements) = readDebts()
        val snapshot = BackupSnapshot(
            accounts = accountRepository.getAll().first(),
            ledgerEntries = ledgerEntryRepository.getAll().first().map { entry ->
                requireNotNull(ledgerEntryRepository.getById(entry.id)) {
                    "A ledger entry changed while creating the backup"
                }
            },
            categories = categoryRepository.getAll().first(),
            incomeSources = incomeSourceRepository.getAll().first(),
            recurringTemplates = recurringTemplateRepository.getAll().first(),
            recurringOccurrences = recurringOccurrenceRepository.getAll().first(),
            budgets = budgetRepository.getAll().first(),
            savingsGoals = savingsGoalRepository.getAll().first(),
            goalContributions = goalContributionRepository.getAll().first(),
            profiles = profileRepository?.getAll()?.first().orEmpty(),
            debtCommitments = debtCommitments,
            debtMovements = debtMovements,
        )
        val document = exportService.export(snapshot, appVersion, clock.now())
        return BackupCodec.encode(document)
    }
}
