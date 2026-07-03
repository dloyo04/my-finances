package com.myfinances.reporting.di

import com.myfinances.reporting.domain.CashFlowService
import com.myfinances.reporting.domain.DashboardService
import com.myfinances.reporting.domain.ProfitAndLossService
import com.myfinances.reporting.export.ReportExportService
import org.koin.dsl.module

/**
 * Koin module for the reporting capability.
 *
 * Reporting is purely derived — it wires against `:shared:ledger`, `:shared:categorization`,
 * `:shared:sources`, and `:shared:exchange`'s EXISTING repository/service ports (via
 * `ledgerModule`/`categorizationModule`/`sourcesModule`/`exchangeModule`, all of which must also
 * be loaded) and owns no database or platform bindings of its own, so there is no
 * `reportingAndroidModule` counterpart.
 */
val reportingModule = module {
    single {
        DashboardService(
            accountRepository = get(),
            ledgerEntryRepository = get(),
            exchangeRateQuoteRepository = get(),
        )
    }
    single {
        ProfitAndLossService(
            ledgerEntryRepository = get(),
            categoryRepository = get(),
            exchangeRateQuoteRepository = get(),
        )
    }
    single { CashFlowService(ledgerEntryRepository = get(), exchangeRateQuoteRepository = get()) }
    single { ReportExportService() }
}
