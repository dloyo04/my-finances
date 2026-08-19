package com.myfinances.feature.ledger

import com.myfinances.ledger.domain.EntryType

/**
 * Every human-facing string this screen renders, in one place — the same
 * "one object, no literals scattered through composables" shape
 * `OnboardingLabels` already uses. Tests assert against these constants
 * instead of duplicating the copy, so a wording change cannot silently
 * desync production and test.
 */
object DashboardLabels {
    // The spec's own exact scenario copy (`ledger-dashboard` spec, "Empty
    // state trigger") — lowercase, no leading capital, matching the reference.
    const val EMPTY_TITLE = "aún sin mover nada"
    const val EMPTY_SUBTITLE = "Registrá tu primer movimiento para ver tu resumen acá."
    const val EMPTY_CTA = "Agregar movimiento"

    const val ADD_ENTRY_CTA = "Agregar movimiento"

    const val FAILED_TITLE = "No pudimos abrir tu resumen"
    const val FAILED_MESSAGE = "Probá de nuevo. Si sigue fallando, reiniciá la aplicación."
    const val RETRY = "Reintentar"

    const val MONTH_CHIP = "Este mes"

    const val RECENT_MOVEMENTS_TITLE = "Movimientos recientes"
    const val SEE_ALL = "Ver todos"

    // The recent-movements subtitle tag design D-F puts in `EntryRow`'s
    // existing `subtitle` slot instead of a new badge slot.
    const val ENTRY_TYPE_INCOME = "Ingreso"
    const val ENTRY_TYPE_EXPENSE = "Gasto"
    const val ENTRY_TYPE_TRANSFER = "Transferencia"
    const val ENTRY_TYPE_ADJUSTMENT = "Ajuste"

    /** A recent entry with no [com.myfinances.reporting.domain.RecentEntry.payee]. */
    const val MOVEMENT_FALLBACK_TITLE = "Movimiento"

    fun entryTypeLabel(entryType: EntryType): String = when (entryType) {
        EntryType.INCOME -> ENTRY_TYPE_INCOME
        EntryType.EXPENSE -> ENTRY_TYPE_EXPENSE
        EntryType.TRANSFER -> ENTRY_TYPE_TRANSFER
        EntryType.ADJUSTMENT -> ENTRY_TYPE_ADJUSTMENT
    }
}
