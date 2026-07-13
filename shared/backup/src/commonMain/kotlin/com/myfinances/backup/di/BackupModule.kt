package com.myfinances.backup.di

import com.myfinances.backup.service.BackupValidationService
import com.myfinances.backup.usecase.CreateBackupUseCase
import com.myfinances.backup.usecase.RestoreBackupUseCase
import kotlinx.datetime.Clock
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Koin module for the backup capability.
 *
 * Unlike a normal capability module, `:shared:backup` owns no database of its own — it
 * composes a single portable bundle out of the repository/writer ports already bound by
 * the ledger, categorization, sources, recurring, budgets, and goals capability modules
 * (see the shared/AGENTS.md backup carve-out), so every one of those six modules must also
 * be loaded for [CreateBackupUseCase] and [RestoreBackupUseCase] to resolve. There is no
 * `backupAndroidModule` counterpart for the same reason `reportingModule` has none.
 *
 * The `"backupAppVersion"` binding is a placeholder until a platform adapter wires the
 * real installed app version (e.g. Android's `BuildConfig.VERSION_NAME`) in — the backup
 * manifest's `appVersion` field is informational only and never validated against it.
 */
val backupModule = module {
    single<Clock> { Clock.System }
    single(named("backupAppVersion")) { "unknown" }

    single { BackupValidationService() }

    factory {
        CreateBackupUseCase(
            accountRepository = get(),
            ledgerEntryRepository = get(),
            categoryRepository = get(),
            incomeSourceRepository = get(),
            recurringTemplateRepository = get(),
            recurringOccurrenceRepository = get(),
            budgetRepository = get(),
            savingsGoalRepository = get(),
            goalContributionRepository = get(),
            appVersion = get(named("backupAppVersion")),
            clock = get(),
        )
    }

    factory {
        RestoreBackupUseCase(
            validationService = get(),
            createBackupUseCase = get(),
            ledgerBackupWriter = get(),
            categorizationBackupWriter = get(),
            sourcesBackupWriter = get(),
            recurringBackupWriter = get(),
            budgetsBackupWriter = get(),
            goalsBackupWriter = get(),
        )
    }
}
