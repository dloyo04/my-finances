package com.nomoney.backup.di

import com.nomoney.backup.service.BackupExportService
import com.nomoney.backup.service.BackupValidationService
import com.nomoney.backup.usecase.CreateBackupUseCase
import com.nomoney.backup.usecase.RestoreBackupUseCase
import kotlin.time.Clock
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
 *
 * `Clock` is qualified rather than bound as the app-wide default: it is a cross-cutting
 * concept this module happens to need, not one it owns, and an unqualified binding here
 * would silently override (or be overridden by) any other module that binds one. When a
 * second capability needs an injected clock, extract a composition-root module and bind it
 * there once instead of widening this.
 */
val backupModule = module {
    single<Clock>(named("backupClock")) { Clock.System }
    single(named("backupAppVersion")) { "unknown" }

    single { BackupValidationService() }
    single { BackupExportService() }

    factory {
        val debts = get<com.nomoney.ledger.repository.DebtRepository>()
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
            exportService = get(),
            appVersion = get(named("backupAppVersion")),
            clock = get(named("backupClock")),
            profileRepository = get(),
            readDebts = debts::readAllForBackup,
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
            profileRepository = get(),
        )
    }
}
