package com.myfinances.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myfinances.money.BaseCurrencyConfig
import com.myfinances.money.CurrencyDefinition
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Reads the base currency and hands it over as display state.
 *
 * It maps the CODE to a [CurrencyDefinition] here rather than letting the
 * screen do it: resolving a code to a symbol and a name is a lookup against
 * the money kernel, and a composable reaching into `CurrencyDefinition.forCode`
 * would put a domain lookup inside the draw path.
 *
 * There is no setter. The base currency is immutable after onboarding — see
 * [SettingsLabels.BASE_CURRENCY_FIXED] — so a ViewModel that could change it
 * would be offering an operation the domain does not support.
 */
class SettingsViewModel(
    baseCurrencyConfig: BaseCurrencyConfig,
    private val appVersion: String,
) : ViewModel() {

    val state: StateFlow<SettingsUiState> = baseCurrencyConfig.baseCurrencyFlow
        .map { code -> SettingsUiState(CurrencyDefinition.forCode(code.value), appVersion) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SettingsUiState(
                baseCurrency = CurrencyDefinition.forCode(baseCurrencyConfig.baseCurrency.value),
                appVersion = appVersion,
            ),
        )

    private companion object {
        /** The usual grace period so a rotation does not tear the flow down and rebuild it. */
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
