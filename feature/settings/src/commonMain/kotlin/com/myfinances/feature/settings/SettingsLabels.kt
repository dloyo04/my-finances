package com.myfinances.feature.settings

/**
 * Every human-facing string this screen renders, in one object — the same
 * shape `DashboardLabels` and `TransactionsListLabels` already use.
 */
object SettingsLabels {
    const val TITLE = "Configuración"

    const val BASE_CURRENCY_LABEL = "Moneda base"

    /**
     * The pill beside the base currency. It is display-only for a reason the
     * whole app rests on: every stored amount and every frozen exchange rate
     * is expressed against this currency, so changing it after the fact would
     * silently reinterpret history rather than convert it.
     */
    const val BASE_CURRENCY_FIXED = "Fija"

    const val SECURITY_SECTION = "Seguridad"
    const val SECURITY_TITLE = "PIN / Biometría"
    const val SECURITY_SUBTITLE = "Bloqueá la app al abrirla"

    /**
     * Honest, and deliberately not a toggle. `:shared:security` is an empty
     * placeholder module — build script only, no source — so the app has no
     * PIN or biometric protection at all today. A control here that looked
     * operable would be a lie about the product's security.
     */
    const val SECURITY_COMING_SOON = "Próximamente"

    const val APP_NAME = "Biyuyo"
    const val TAGLINE = "Deja fluir el biyuyo"

    const val MASCOT_DESCRIPTION = "Biyuyito, la mascota de Biyuyo"
}
