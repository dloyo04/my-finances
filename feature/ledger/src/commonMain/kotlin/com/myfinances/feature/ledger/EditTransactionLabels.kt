package com.myfinances.feature.ledger

import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.money.MoneyDisplayFormatter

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

    /** The split-allocation editor's own "add a category line" affordance — shown both below the
     * single-category picker (tapping it starts a split) and below the split editor's own row
     * list (tapping it appends another empty row), since both actions read the same to a user. */
    const val ADD_ALLOCATION_LABEL = "+ Categoría"

    /** Shown in an allocation row's category picker before the user has chosen one — every
     * allocation needs a real category ([AllocationProblem.NoCategory]), so unlike the
     * single-category picker there is no "uncategorized" option to fall back to. */
    const val ALLOCATION_CATEGORY_PLACEHOLDER = "Elegí una categoría"

    const val REMAINING_LABEL = "Restante"

    /** "Monto (USD)" — the amount field's own currency is fixed at load time (design D13's
     * "no currency picker" note), so it is shown alongside the label rather than edited. */
    fun amountLabel(currency: CurrencyCode): String = "$AMOUNT_LABEL (${currency.value})"

    /** Distinguishes each split-allocation row's own amount field for accessibility/testing —
     * plain "Monto" would collide across rows the way [ADD_ALLOCATION_LABEL] deliberately does
     * not need to (there is only ever one "add" affordance visible per section). */
    fun allocationAmountLabel(index: Int): String = "Monto categoría ${index + 1}"

    fun removeAllocationContentDescription(index: Int): String = "Quitar categoría ${index + 1}"

    /** The split editor's live "Restante: $X" line — [TransactionEditValidation.remainingAllocation]
     * supplies the value, this only formats it, same split as every other money-display call site
     * in this module ([saveErrorMessage] does not format money, so there is no existing precedent
     * to violate here; this mirrors `TransactionDetailScreen`'s own `MoneyDisplayFormatter` use). */
    fun remainingLine(remaining: Money): String {
        val formatted = MoneyDisplayFormatter.format(remaining)
        return "$REMAINING_LABEL: ${formatted.sign.glyph}${formatted.symbol} ${formatted.amount}"
    }

    fun amountProblemMessage(problem: AmountProblem): String = when (problem) {
        AmountProblem.NotANumber -> "Escribí un número válido."
        AmountProblem.Ambiguous -> "Usá un solo separador decimal, por ejemplo 1234.56."
        AmountProblem.NotPositive -> "El monto debe ser mayor a cero."
    }

    fun allocationProblemMessage(problem: AllocationProblem): String = when (problem) {
        is AllocationProblem.SumMismatch -> "Los montos no suman el total del movimiento."
        AllocationProblem.EmptySlice -> "Cada categoría necesita un monto mayor a cero."
        AllocationProblem.NoCategory -> "Elegí una categoría para cada línea."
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
