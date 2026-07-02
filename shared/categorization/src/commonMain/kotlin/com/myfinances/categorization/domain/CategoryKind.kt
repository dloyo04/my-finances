package com.myfinances.categorization.domain

/**
 * Which entry types a category may be attached to.
 *
 * Enforcing that a ledger entry's type matches its category's kind is the ledger's
 * responsibility, not this module's — categorization only carries the constraint here.
 */
enum class CategoryKind {
    INCOME,
    EXPENSE,
    BOTH,
}
