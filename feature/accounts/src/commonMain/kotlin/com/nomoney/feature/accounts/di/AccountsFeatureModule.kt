package com.nomoney.feature.accounts.di

import com.nomoney.feature.accounts.AccountsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val accountsFeatureModule = module {
    viewModel {
        AccountsViewModel(
            accountRepository = get(),
            ledgerEntryRepository = get(),
            profileRepository = get(),
            activeProfileConfig = get(),
            balanceService = get(),
            reconciliationService = get(),
            createAccountUseCase = get(),
            editAccountUseCase = get(),
            archiveAccountUseCase = get(),
            createTransferUseCase = get(),
            convertAccountCurrencyUseCase = get(),
        )
    }
}
