package com.nomoney.feature.quickentry.di

import com.nomoney.feature.quickentry.QuickEntryViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val quickEntryFeatureModule = module {
    viewModel {
        QuickEntryViewModel(
            accountRepository = get(),
            ledgerEntryRepository = get(),
            categoryRepository = get(),
            quoteRepository = get(),
            activeProfileConfig = get(),
            createTransactionUseCase = get(),
            createTransferUseCase = get(),
            createCategoryUseCase = get(),
            localModel = getOrNull(),
            debtRepository = getOrNull(),
        )
    }
}
