package com.myfinances.feature.quickentry.di

import com.myfinances.feature.quickentry.QuickEntryViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val quickEntryFeatureModule = module {
    viewModel {
        QuickEntryViewModel(
            accountRepository = get(),
            categoryRepository = get(),
            quoteRepository = get(),
            activeProfileConfig = get(),
            createTransactionUseCase = get(),
            createTransferUseCase = get(),
            createCategoryUseCase = get(),
        )
    }
}
