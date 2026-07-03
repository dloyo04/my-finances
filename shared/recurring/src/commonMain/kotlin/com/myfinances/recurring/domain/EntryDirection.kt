package com.myfinances.recurring.domain

/**
 * The economic direction a [RecurringTemplate] materializes into when it generates a
 * [com.myfinances.ledger.domain.LedgerEntry].
 *
 * Derived from which account reference is set on the template: [destinationId] present
 * means money flows IN ([INCOME]); [sourceId] present means money flows OUT ([EXPENSE]).
 * A recurring template never represents a transfer — exactly one of the two ids is set
 * (enforced by [RecurringTemplate]'s invariants), so the direction is always unambiguous.
 */
enum class EntryDirection {
    INCOME,
    EXPENSE,
}
