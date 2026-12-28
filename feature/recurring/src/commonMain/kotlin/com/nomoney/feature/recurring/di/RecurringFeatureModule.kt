package com.nomoney.feature.recurring.di

import com.nomoney.feature.recurring.RecurringViewModel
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
            createTransaction = get(),
            detectedSubscriptionsLoader = getOrNull(),
        )
    }
}
