package com.myfinances.feature.ledger

/**
 * Every human-facing string the TransactionsList screen renders, in one place — same shape as
 * [DashboardLabels]. Tests assert against these constants instead of duplicating the copy, so a
 * wording change cannot silently desync production and test.
 *
 * `EMPTY_SEARCH_*` reuses the design reference's `emptyFiltered` copy verbatim (product decision,
 * `sdd/ledger-transactions-list/spec`) — search text is the only "filter" this PR has, but the
 * copy is written generically so it still reads correctly once the 7 filter chips land in PR2.
 */
object TransactionsListLabels {
    const val EMPTY_NO_DATA_TITLE = "Aún no hay movimientos"
    const val EMPTY_NO_DATA_CTA = "Anotar mi primer movimiento"

    const val EMPTY_SEARCH_TITLE = "Nada por aquí con esos filtros"
    const val EMPTY_SEARCH_CTA = "Limpiar filtros"
}
