package com.nomoney.reporting.domain

import com.nomoney.ledger.domain.DebtCommitment
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money

/** Credits distinguish excess collected from excess paid, not negative debts. */
data class DebtPositionTotals(val receivables: Money, val payables: Money, val receivableCredits: Money, val payableCredits: Money)

/** Positions are grouped by commitment currency; no implicit conversion is performed. */
class DebtPositionService {
    fun summarize(commitments: List<DebtCommitment>, movements: List<DebtMovement>): Map<CurrencyCode, DebtPositionTotals> {
        require(commitments.map { it.id }.distinct().size == commitments.size)
        require(movements.map { it.id }.distinct().size == movements.size)
        require(movements.map { it.ledgerEntryId }.distinct().size == movements.size)
        val ids = commitments.map { it.id }.toSet()
        require(movements.all { it.commitmentId in ids })
        val events = movements.groupBy { it.commitmentId }
        val totals = mutableMapOf<CurrencyCode, DebtPositionTotals>()
        for (commitment in commitments) {
            val currency = commitment.promised.currency
            val zero = Money.zero(currency)
            val previous = totals[currency] ?: DebtPositionTotals(zero, zero, zero, zero)
            val position = commitment.position(events[commitment.id].orEmpty())
            totals[currency] = when (commitment.direction) {
                DebtDirection.OWE -> previous.copy(payables = previous.payables + position.outstanding, receivableCredits = previous.receivableCredits + position.credit)
                DebtDirection.OWED_TO_ME -> previous.copy(receivables = previous.receivables + position.outstanding, payableCredits = previous.payableCredits + position.credit)
            }
        }
        return totals
    }
}
