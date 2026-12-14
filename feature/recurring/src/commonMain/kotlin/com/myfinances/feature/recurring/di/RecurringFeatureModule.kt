package com.myfinances.feature.recurring.di

import com.myfinances.feature.recurring.RecurringViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val recurringFeatureModule = module {
    viewModel {
        RecurringViewModel(
            templateRepository = get(),
            accountRepository = get(),
            categoryRepository = get(),
            baseCurrencyConfig = get(),
            createTemplate = get(),
            editTemplate = get(),
            pauseTemplate = get(),
            resumeTemplate = get(),
            cancelTemplate = get(),
            processDueTemplates = get(),
        )
    }
}
