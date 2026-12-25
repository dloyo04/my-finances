package com.nomoney.feature.rates.di

import com.nomoney.feature.rates.ConverterViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val ratesFeatureModule = module {
    viewModel {
        ConverterViewModel(
            quoteRepository = get(),
            syncManager = get(),
        )
    }
}
