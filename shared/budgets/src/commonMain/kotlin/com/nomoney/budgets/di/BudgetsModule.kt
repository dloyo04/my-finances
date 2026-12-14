package com.nomoney.budgets.di

import com.nomoney.budgets.db.BudgetsDatabase
import com.nomoney.budgets.db.RoomBudgetRepository
import com.nomoney.budgets.db.RoomBudgetsBackupWriter
import com.nomoney.budgets.repository.BudgetRepository
import com.nomoney.budgets.repository.BudgetsBackupWriter
import com.nomoney.budgets.usecase.CalculateAvailableToBudgetUseCase
import com.nomoney.budgets.usecase.CalculateBudgetSpentUseCase
import com.nomoney.budgets.usecase.CreateBudgetUseCase
import com.nomoney.budgets.usecase.DeleteBudgetUseCase
import com.nomoney.budgets.usecase.EditBudgetUseCase
import com.nomoney.budgets.usecase.GetBudgetMonthViewUseCase
import com.nomoney.budgets.usecase.GetUnbudgetedCategoriesUseCase
import org.koin.dsl.module

/**
 * Koin module for the budgets capability.
 *
 * Wires the Room-backed repository adapter against the [BudgetsDatabase] singleton (provided
 * by androidMain's `budgetsAndroidModule`) and the use cases, including
 * [CalculateBudgetSpentUseCase] which also depends on `:shared:reporting`'s
 * `ProfitAndLossService` (wired by `reportingModule`, which must also be loaded).
 */
val budgetsModule = module {
    single<BudgetRepository> {
        RoomBudgetRepository(get<BudgetsDatabase>().budgetDao())
    }
    single<BudgetsBackupWriter> {
        RoomBudgetsBackupWriter(get<BudgetsDatabase>().budgetWriteDao())
    }

    factory { CreateBudgetUseCase(get()) }
    factory { EditBudgetUseCase(get()) }
    factory { DeleteBudgetUseCase(get()) }
    factory { CalculateBudgetSpentUseCase(get(), get()) }
    factory { CalculateAvailableToBudgetUseCase(get(), get(), get(), get()) }
    factory { GetBudgetMonthViewUseCase(get(), get(), get()) }
    factory { GetUnbudgetedCategoriesUseCase(get(), get()) }
}
