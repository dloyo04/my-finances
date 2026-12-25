package com.nomoney.goals.di

import com.nomoney.goals.db.GoalsDatabase
import com.nomoney.goals.db.RoomGoalContributionRepository
import com.nomoney.goals.db.RoomGoalsBackupWriter
import com.nomoney.goals.db.RoomSavingsGoalRepository
import com.nomoney.goals.domain.GoalAnalyticsService
import com.nomoney.goals.repository.GoalContributionRepository
import com.nomoney.goals.repository.GoalsBackupWriter
import com.nomoney.goals.repository.SavingsGoalRepository
import com.nomoney.goals.usecase.ArchiveSavingsGoalUseCase
import com.nomoney.goals.usecase.CalculateGoalProgressUseCase
import com.nomoney.goals.usecase.CreateSavingsGoalUseCase
import com.nomoney.goals.usecase.EditSavingsGoalUseCase
import com.nomoney.goals.usecase.GetGoalProjectionUseCase
import com.nomoney.goals.usecase.GetGoalsUseCase
import com.nomoney.goals.usecase.RecordGoalContributionUseCase
import org.koin.dsl.module

/**
 * Koin module for the goals capability.
 *
 * Wires the Room-backed repository adapters against the [GoalsDatabase] singleton (provided
 * by androidMain's `goalsAndroidModule`), the pure [GoalAnalyticsService], and the use
 * cases. [CalculateGoalProgressUseCase] also depends on `:shared:ledger`'s
 * `AccountRepository`/`LedgerEntryRepository` (wired by `ledgerModule`, which must also be
 * loaded) for LINKED-mode live balance derivation; [CreateSavingsGoalUseCase] and
 * [EditSavingsGoalUseCase] depend on the same `AccountRepository` to guard a linked goal's
 * target currency against its account's currency.
 */
val goalsModule = module {
    single<SavingsGoalRepository> {
        RoomSavingsGoalRepository(get<GoalsDatabase>().savingsGoalDao())
    }
    single<GoalContributionRepository> {
        RoomGoalContributionRepository(get<GoalsDatabase>().goalContributionDao())
    }
    single<GoalsBackupWriter> { RoomGoalsBackupWriter(get<GoalsDatabase>().goalsWriteDao()) }
    single { GoalAnalyticsService() }

    factory { CreateSavingsGoalUseCase(get(), get()) }
    factory { EditSavingsGoalUseCase(get(), get()) }
    factory { ArchiveSavingsGoalUseCase(get()) }
    factory { RecordGoalContributionUseCase(get(), get()) }
    factory { CalculateGoalProgressUseCase(get(), get(), get(), get()) }
    factory { GetGoalsUseCase(get(), get(), get(), get()) }
    factory { GetGoalProjectionUseCase(get(), get()) }
}
