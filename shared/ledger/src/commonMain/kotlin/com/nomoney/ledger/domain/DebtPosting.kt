package com.nomoney.ledger.domain

import kotlin.time.Instant

fun DebtCommitment.cashEntryFor(
    movement: DebtMovement,
    accountId: String,
    postingId: String,
    occurredAt: Instant,
    recordedAt: Instant,
): LedgerEntry {
    require(movement.commitmentId == id && movement.commitmentAmount.currency == promised.currency)
    require(accountId.isNotBlank() && postingId.isNotBlank())
    val incoming = (direction == DebtDirection.OWE) == (movement.kind == DebtMovementKind.DELIVERY)
    val actual = movement.actualAmount
    val posting = Posting(
        id = postingId,
        ledgerEntryId = movement.ledgerEntryId,
        accountId = accountId,
        amount = if (incoming) actual.amount else actual.amount.negate(),
        currency = actual.currency,
    )
    return LedgerEntry(
        id = movement.ledgerEntryId,
        entryType = if (incoming) EntryType.INCOME else EntryType.EXPENSE,
        postings = listOf(posting),
        occurredAt = occurredAt,
        recordedAt = recordedAt,
        payee = counterpartyName,
    )
}
