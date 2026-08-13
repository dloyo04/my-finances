package com.myfinances.budgets.di

import com.myfinances.budgets.db.BudgetsDatabase
import com.myfinances.budgets.db.RoomBudgetRepository
import com.myfinances.budgets.db.RoomBudgetsBackupWriter
import com.myfinances.budgets.repository.BudgetRepository
import com.myfinances.budgets.repository.BudgetsBackupWriter
import com.myfinances.budgets.usecase.CalculateAvailableToBudgetUseCase
import com.myfinances.budgets.usecase.CalculateBudgetSpentUseCase
import com.myfinances.budgets.usecase.CreateBudgetUseCase
import com.myfinances.budgets.usecase.DeleteBudgetUseCase
import com.myfinances.budgets.usecase.EditBudgetUseCase
import com.myfinances.budgets.usecase.GetBudgetMonthViewUseCase
import com.myfinances.budgets.usecase.GetUnbudgetedCategoriesUseCase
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
