package com.myfinances.goals.di

import com.myfinances.goals.db.GoalsDatabase
import com.myfinances.goals.db.RoomGoalContributionRepository
import com.myfinances.goals.db.RoomGoalsBackupWriter
import com.myfinances.goals.db.RoomSavingsGoalRepository
import com.myfinances.goals.domain.GoalAnalyticsService
import com.myfinances.goals.repository.GoalContributionRepository
import com.myfinances.goals.repository.GoalsBackupWriter
import com.myfinances.goals.repository.SavingsGoalRepository
import com.myfinances.goals.usecase.ArchiveSavingsGoalUseCase
import com.myfinances.goals.usecase.CalculateGoalProgressUseCase
import com.myfinances.goals.usecase.CreateSavingsGoalUseCase
import com.myfinances.goals.usecase.EditSavingsGoalUseCase
import com.myfinances.goals.usecase.GetGoalProjectionUseCase
import com.myfinances.goals.usecase.GetGoalsUseCase
import com.myfinances.goals.usecase.RecordGoalContributionUseCase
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
