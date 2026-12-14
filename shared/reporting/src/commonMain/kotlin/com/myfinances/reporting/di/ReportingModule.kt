package com.myfinances.reporting.di

import com.myfinances.reporting.domain.CashFlowService
import com.myfinances.reporting.domain.DashboardHomeService
import com.myfinances.reporting.domain.DashboardService
import com.myfinances.reporting.domain.ProfitAndLossService
import com.myfinances.reporting.domain.TransactionDetailService
import com.myfinances.reporting.domain.TransactionsListService
import com.myfinances.reporting.export.ReportExportService
import com.myfinances.reporting.usecase.GetDashboardHomeUseCase
import com.myfinances.reporting.usecase.GetEntryFormUseCase
import com.myfinances.reporting.usecase.GetOfficialCrossRateUseCase
import com.myfinances.reporting.usecase.GetTransactionDetailUseCase
import com.myfinances.reporting.usecase.GetTransactionEditFormUseCase
import com.myfinances.reporting.usecase.GetTransactionsListUseCase
import org.koin.dsl.module

/**
 * Koin module for the reporting capability.
 *
 * Reporting is purely derived — it wires against `:shared:ledger`, `:shared:categorization`,
 * and `:shared:sources`' EXISTING repository ports (via `ledgerModule`/`categorizationModule`/
 * `sourcesModule`, which must also be loaded) and owns no database or platform bindings of its
 * own, so there is no `reportingAndroidModule` counterpart.
 *
 * [GetDashboardHomeUseCase] also resolves a `BaseCurrencyConfig` — that type lives in
 * `:shared:money` (already an `api` dependency here) but its singleton is registered by
 * `onboardingModule`. `sharedModules` always loads `onboardingModule` alongside `reportingModule`
 * (see `shared/src/commonMain/kotlin/com/myfinances/di/SharedModule.kt`), the same precondition
 * this file's class doc already states for the ledger/categorization/sources ports above.
 */
val reportingModule = module {
    single { DashboardService(accountRepository = get(), ledgerEntryRepository = get()) }
    single { ProfitAndLossService(ledgerEntryRepository = get(), categoryRepository = get()) }
    single { CashFlowService(ledgerEntryRepository = get()) }
    single { ReportExportService() }
    single { DashboardHomeService() }
    single {
        GetDashboardHomeUseCase(
            accountRepository = get(),
            ledgerEntryRepository = get(),
            categoryRepository = get(),
            baseCurrencyConfig = get(),
            dashboardService = get(),
            profitAndLossService = get(),
            dashboardHomeService = get(),
            activeProfileConfig = get(),
        )
    }
    single { TransactionsListService() }
    single {
        GetTransactionsListUseCase(
            accountRepository = get(),
            ledgerEntryRepository = get(),
            categoryRepository = get(),
            transactionsListService = get(),
            activeProfileConfig = get(),
        )
    }
    single { TransactionDetailService() }
    single {
        GetTransactionDetailUseCase(
            ledgerEntryRepository = get(),
            accountRepository = get(),
            categoryRepository = get(),
            transactionDetailService = get(),
        )
    }
    single {
        GetTransactionEditFormUseCase(
            ledgerEntryRepository = get(),
            accountRepository = get(),
            categoryRepository = get(),
        )
    }
    single {
        GetEntryFormUseCase(
            ledgerEntryRepository = get(),
            accountRepository = get(),
            categoryRepository = get(),
            incomeSourceRepository = get(),
        )
    }
    single { GetOfficialCrossRateUseCase(exchangeRateQuoteRepository = get()) }
}
