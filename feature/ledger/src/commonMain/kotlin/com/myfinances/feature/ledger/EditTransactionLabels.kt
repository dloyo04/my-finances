package com.myfinances.feature.ledger

import com.myfinances.money.CurrencyCode

/**
 * Every human-facing string [EditTransactionScreen] renders, in one place — same shape as
 * [TransactionDetailLabels]. Field labels shared with the read-only detail screen
 * ([TransactionDetailLabels.ACCOUNT_SINGLE_LABEL], `CATEGORY_LABEL`, `PAYEE_LABEL`, `NOTE_LABEL`,
 * `DATE_LABEL`) and the retry copy ([DashboardLabels.RETRY]) are reused directly rather than
 * duplicated — the same cross-screen reuse precedent [TransactionDetailLabels] itself already
 * documents for [DashboardLabels.RETRY].
 */
object EditTransactionLabels {
    const val TITLE = "Editar movimiento"
    const val CLOSE_CONTENT_DESCRIPTION = "Cerrar"
    const val SAVE_CONTENT_DESCRIPTION = "Guardar"
    const val SAVE_BUTTON_LABEL = "Guardar cambios"

    const val AMOUNT_LABEL = "Monto"
    const val PAYEE_PLACEHOLDER = "Ej: Supermercado Central"
    const val NOTE_PLACEHOLDER = "Ej: Compra semanal"

    const val UNCATEGORIZED_VALUE = "Sin categorizar"
    const val UNCATEGORIZED_OPTION_LABEL = "Sin categorizar"
    const val UNKNOWN_ACCOUNT_VALUE = "-"

    const val DISCARD_TITLE = "¿Descartar cambios?"
    const val DISCARD_MESSAGE = "Vas a perder las modificaciones que hiciste en este movimiento."
    const val DISCARD_CONFIRM = "Descartar"
    const val DISCARD_CANCEL = "Seguir editando"

    /** "Monto (USD)" — the amount field's own currency is fixed at load time (design D13's
     * "no currency picker" note), so it is shown alongside the label rather than edited. */
    fun amountLabel(currency: CurrencyCode): String = "$AMOUNT_LABEL (${currency.value})"

    /** The split-allocation editor is a later increment (design WU6b); until it lands, an entry
     * already split across categories shows this instead of a picker, so 6a never silently
     * discards or corrupts data it cannot yet edit. */
    fun splitPlaceholder(count: Int): String = "$count categorías (edición próximamente)"

    fun amountProblemMessage(problem: AmountProblem): String = when (problem) {
        AmountProblem.NotANumber -> "Escribí un número válido."
        AmountProblem.Ambiguous -> "Usá un solo separador decimal, por ejemplo 1234.56."
        AmountProblem.NotPositive -> "El monto debe ser mayor a cero."
    }

    fun saveErrorMessage(error: SaveError): String = when (error) {
        SaveError.CannotEditReconciliationAdjustment -> "No podés editar un ajuste de conciliación."
        SaveError.EntryNotFound -> "No encontramos este movimiento."
        SaveError.CannotChangeEntryType -> "No podés cambiar el tipo de movimiento."
        SaveError.CannotEditArchivedEntry -> "No podés editar un movimiento archivado."
        SaveError.NotATransfer -> "Este movimiento ya no es una transferencia."
        SaveError.InvalidAmount -> "El monto debe ser mayor a cero."
        SaveError.MissingConversionInfo -> "Necesitamos una tasa de cambio para guardar este monto."
        SaveError.FormInvalid -> "Revisá los datos del formulario."
    }
}
