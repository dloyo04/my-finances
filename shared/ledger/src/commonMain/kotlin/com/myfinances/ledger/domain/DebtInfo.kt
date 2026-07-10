package com.myfinances.ledger.domain

import kotlinx.datetime.Instant

/**
 * Debt Mode marking for a [LedgerEntry] — tracks money owed by the user ([DebtDirection.OWE])
 * or owed to the user ([DebtDirection.OWED_TO_ME]) by [counterpartyName].
 *
 * Invariant: [settledAt] is null if and only if [status] is [DebtStatus.OPEN], and non-null
 * if and only if [status] is [DebtStatus.SETTLED] — validated on construction, mirroring
 * [LedgerEntry.archivedAt]'s null-iff-active convention. Use [settle] to transition
 * OPEN -> SETTLED and [reopen] to transition SETTLED -> OPEN; both return a new instance that
 * already satisfies the invariant.
 */
data class DebtInfo(
    val direction: DebtDirection,
    val counterpartyName: String,
    val status: DebtStatus,
    val settledAt: Instant?,
) {
    init {
        require(counterpartyName.isNotBlank()) { "counterpartyName must not be blank" }
        require((status == DebtStatus.SETTLED) == (settledAt != null)) {
            "settledAt must be non-null if and only if status is SETTLED: " +
                "status=$status, settledAt=$settledAt"
        }
    }

    /** Returns a copy transitioned to [DebtStatus.SETTLED], with [settledAt] set to [at]. */
    fun settle(at: Instant): DebtInfo = copy(status = DebtStatus.SETTLED, settledAt = at)

    /** Returns a copy transitioned back to [DebtStatus.OPEN], clearing [settledAt] to null. */
    fun reopen(): DebtInfo = copy(status = DebtStatus.OPEN, settledAt = null)
}

/** Which side of a debt the user is on. */
enum class DebtDirection {
    /** The user owes [DebtInfo.counterpartyName]. */
    OWE,

    /** [DebtInfo.counterpartyName] owes the user. */
    OWED_TO_ME,
}

/** Lifecycle status of a [DebtInfo]. */
enum class DebtStatus {
    OPEN,
    SETTLED,
}
