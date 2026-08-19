package com.myfinances.feature.settings.di

import com.myfinances.feature.settings.SettingsViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * This feature's Koin bindings, declared by the feature itself — the same way
 * every `:shared:*` capability and `:feature:onboarding` already do.
 *
 * [appVersion] arrives as a FUNCTION PARAMETER captured by the binding rather
 * than as a `single<String>` in the graph. A bare String in a Koin container is
 * a landmine — the next module that injects one gets this by type — and a
 * qualified single would not be found by constructor-reflection binding
 * anyway. Capturing it keeps the wiring explicit and the graph clean.
 *
 * It comes from the composition root because this module also builds for iOS,
 * where `BuildConfig` does not exist.
 */
fun settingsFeatureModule(appVersion: String): Module = module {
    viewModel { SettingsViewModel(baseCurrencyConfig = get(), appVersion = appVersion) }
}
