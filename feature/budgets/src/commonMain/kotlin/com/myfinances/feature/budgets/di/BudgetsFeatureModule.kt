package com.myfinances.feature.budgets.di

import com.myfinances.feature.budgets.BudgetsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val budgetsFeatureModule = module {
    viewModel {
        BudgetsViewModel(
            getBudgetMonthView = get(),
            getUnbudgetedCategories = get(),
            createBudget = get(),
            editBudget = get(),
            deleteBudget = get(),
            baseCurrencyConfig = get(),
        )
    }
}
