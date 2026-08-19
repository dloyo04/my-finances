package com.myfinances.feature.settings

import com.myfinances.money.CurrencyDefinition

/**
 * What the settings screen renders.
 *
 * A single data class rather than a sealed hierarchy: unlike the dashboard,
 * this screen has no failure or empty case to model. The base currency is
 * chosen during onboarding and held in memory from then on, so there is
 * always exactly one answer and never a load to wait on.
 */
data class SettingsUiState(
    val baseCurrency: CurrencyDefinition,
    val appVersion: String,
)
