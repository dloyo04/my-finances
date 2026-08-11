package com.myfinances.feature.ledger.di

import com.myfinances.feature.ledger.DashboardViewModel
import com.myfinances.feature.ledger.TransactionsListViewModel
import com.myfinances.reporting.usecase.GetDashboardHomeUseCase
import com.myfinances.reporting.usecase.GetTransactionsListUseCase
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Koin module for the ledger feature (the Dashboard home and TransactionsList screens).
 *
 * It lives here rather than in the composition root for the same reason every
 * `:shared:*` capability and `feature/onboarding` own their own `di/`: a
 * module that declares what it needs can be loaded by a second platform
 * without that platform re-deriving the wiring.
 *
 * [GetDashboardHomeUseCase] is adapted to [DashboardViewModel]'s own
 * `LoadDashboardHome` function type at this boundary — same indirection
 * `onboardingFeatureModule` uses for `SetupUseCase`/`RunSetup`, which is why
 * the ViewModel's own tests need no Koin container. [GetTransactionsListUseCase]
 * is adapted to [TransactionsListViewModel]'s `LoadTransactionsList` the same way.
 */
val ledgerFeatureModule = module {
    viewModel {
        val getDashboardHome: GetDashboardHomeUseCase = get()
        DashboardViewModel(loadDashboardHome = { from, to -> getDashboardHome(from, to) })
    }
    viewModel {
        val getTransactionsList: GetTransactionsListUseCase = get()
        TransactionsListViewModel(loadTransactionsList = { getTransactionsList() })
    }
}
