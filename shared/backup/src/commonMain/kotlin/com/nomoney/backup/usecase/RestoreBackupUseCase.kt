package com.nomoney.backup.usecase

import com.nomoney.backup.domain.MissingLedgerMetadataConfirmationException
import com.nomoney.backup.domain.RestoreModule
import com.nomoney.backup.domain.RestoreResult
import com.nomoney.backup.service.BackupCodec
import com.nomoney.backup.service.BackupValidationService
import com.nomoney.budgets.repository.BudgetsBackupWriter
import com.nomoney.categorization.repository.CategorizationBackupWriter
import com.nomoney.goals.repository.GoalsBackupWriter
import com.nomoney.ledger.repository.LedgerBackupWriter
import com.nomoney.ledger.repository.ProfileRepository
import com.nomoney.recurring.repository.RecurringBackupWriter
import com.nomoney.sources.repository.SourcesBackupWriter
import kotlinx.coroutines.CancellationException

class RestoreBackupUseCase(
    private val validationService: BackupValidationService,
    private val createBackupUseCase: CreateBackupUseCase,
    private val ledgerBackupWriter: LedgerBackupWriter,
    private val categorizationBackupWriter: CategorizationBackupWriter,
    private val sourcesBackupWriter: SourcesBackupWriter,
    private val recurringBackupWriter: RecurringBackupWriter,
    private val budgetsBackupWriter: BudgetsBackupWriter,
    private val goalsBackupWriter: GoalsBackupWriter,
    private val profileRepository: ProfileRepository? = null,
) {

    fun requiresMetadataConfirmation(json: String): Boolean {
        val document = BackupCodec.decode(json)
        validationService.validate(document)
        return BackupCodec.lacksLedgerMetadata(document)
    }

    suspend operator fun invoke(json: String, confirmMissingMetadata: Boolean = false): RestoreResult {
        val document = BackupCodec.decode(json)
        val plan = validationService.validate(document)
        if (BackupCodec.lacksLedgerMetadata(document) && !confirmMissingMetadata) {
            throw MissingLedgerMetadataConfirmationException()
        }

        // deliberately left unguarded: if capturing the safety snapshot itself fails, there
        // is no recovery path to hand back, so that failure propagates as a thrown
        // exception rather than a RestoreResult.Failed — restore must not proceed without one
        val safetySnapshot = createBackupUseCase()

        val writeSteps: List<Pair<RestoreModule, suspend () -> Unit>> = listOf(
            RestoreModule.CATEGORIZATION to { categorizationBackupWriter.replaceAll(plan.categories) },
            RestoreModule.SOURCES to { sourcesBackupWriter.replaceAll(plan.incomeSources) },
            RestoreModule.LEDGER to {
                profileRepository?.let { repo ->
                    repo.ensureDefaultProfile()
                    for (profile in plan.profiles) {
                        if (repo.getById(profile.id) != null) {
                            repo.update(profile)
                        } else {
                            repo.create(profile)
                        }
                    }
                }
                ledgerBackupWriter.replaceAll(
                    accounts = plan.accounts,
                    entries = plan.ledgerEntries,
                    debtCommitments = plan.debtCommitments,
                    debtMovements = plan.debtMovements,
                )
            },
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
