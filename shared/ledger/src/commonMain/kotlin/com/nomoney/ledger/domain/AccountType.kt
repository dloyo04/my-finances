package com.nomoney.ledger.domain

/**
 * Account types available in v1 (R-ACC-02).
 *
 * - CASH, BANK, SAVINGS: liquid accounts — contribute to the dashboard liquid balance.
 * - CREDIT_CARD_RESERVED: typed as credit card for future v1.2 liability semantics,
 *   but behaves as a plain running-balance account in v1. NOT liquid.
 */
enum class AccountType {
    CASH,
    BANK,
    CARD,
    SAVINGS,
    CREDIT_CARD_RESERVED,
}
