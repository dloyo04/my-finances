package com.myfinances.feature.ledger

import com.myfinances.ledger.domain.DebtDirection
import com.myfinances.ledger.domain.DebtInfo
import com.myfinances.ledger.domain.DebtStatus
import com.myfinances.ledger.domain.ReconciliationStatus
import com.myfinances.reporting.domain.TransactionSubtitle

/**
 * Every human-facing string the TransactionsList screen renders, in one place — same shape as
 * [DashboardLabels]. Tests assert against these constants/functions instead of duplicating the
 * copy, so a wording change cannot silently desync production and test.
 *
 * `EMPTY_SEARCH_*` reuses the design reference's `emptyFiltered` copy verbatim (product decision,
 * `sdd/ledger-transactions-list/spec`) — search text is the only "filter" this PR has, but the
 * copy is written generically so it still reads correctly once the 7 filter chips land in PR2.
 */
object TransactionsListLabels {
    // Shown only in the top bar this screen renders when pushed with a
    // non-null `onBack` (Dashboard's "Ver todos") — the tab instance has no
    // top bar at all, so it never shows this copy.
    const val TITLE = "Movimientos"
    const val BACK_CONTENT_DESCRIPTION = "Volver"

    const val EMPTY_NO_DATA_TITLE = "Sin movimientos"
    const val EMPTY_NO_DATA_CTA = "Registrar movimiento"

    const val EMPTY_SEARCH_TITLE = "Sin resultados para estos filtros"
    const val EMPTY_SEARCH_CTA = "Limpiar filtros"

    const val FAILED_TITLE = "No se pudieron cargar los movimientos"
    const val FAILED_MESSAGE = "Intenta de nuevo. Si el problema persiste, reinicia la aplicación."

    const val SEARCH_LABEL = "Buscar"
    const val SEARCH_PLACEHOLDER = "Comercio o nota"

    private const val SUBTITLE_UNCATEGORIZED_PREFIX = "Sin categorizar"
    private const val SUBTITLE_SPLIT_PREFIX = "Varias categorías"
    private const val TRANSFER_ARROW = "→"

    /**
     * Renders [subtitle]'s structured data as the Spanish string [com.myfinances.ui.entry.EntryRow]
     * shows under a row's title — `:shared:reporting` carries zero UI copy (design D3), so this is
     * the one place [com.myfinances.reporting.domain.TransactionSubtitle] becomes text.
     */
    fun subtitle(subtitle: TransactionSubtitle): String = when (subtitle) {
        is TransactionSubtitle.Categorized -> "${subtitle.categoryName} · ${subtitle.accountName}"
        is TransactionSubtitle.Transfer -> "${subtitle.fromAccountName} $TRANSFER_ARROW ${subtitle.toAccountName}"
        is TransactionSubtitle.Split -> "$SUBTITLE_SPLIT_PREFIX · ${subtitle.accountName}"
        is TransactionSubtitle.Uncategorized -> "$SUBTITLE_UNCATEGORIZED_PREFIX · ${subtitle.accountName}"
    }

    /** The tag-count badge text (R4) — Spanish singular/plural agreement matters at exactly 1. */
    fun tagCountLabel(count: Int): String = if (count == 1) "1 etiqueta" else "$count etiquetas"

    /** The debt badge text (R4) — direction first, then a settled qualifier once [DebtInfo.status] resolves. */
    fun debtLabel(debtInfo: DebtInfo): String {
        val direction = when (debtInfo.direction) {
            DebtDirection.OWE -> "Por pagar"
            DebtDirection.OWED_TO_ME -> "Por cobrar"
        }
        return if (debtInfo.status == DebtStatus.SETTLED) "$direction (saldado)" else direction
    }

    /**
     * The reconciliation badge text (R4). Callers only invoke this once they have already
     * excluded [ReconciliationStatus.UNRECONCILED] (spec: no badge for the default status).
     */
    fun reconciliationLabel(status: ReconciliationStatus): String = when (status) {
        ReconciliationStatus.UNRECONCILED -> ""
        ReconciliationStatus.RECONCILED -> "Conciliado"
        ReconciliationStatus.LOCKED -> "Bloqueado"
    }
}
