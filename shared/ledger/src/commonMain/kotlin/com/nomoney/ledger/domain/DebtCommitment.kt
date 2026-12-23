package com.nomoney.ledger.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money

/** A promise, independent of any ledger posting or historical debt marker. */
data class DebtCommitment(
    val id: String,
    val direction: DebtDirection,
    val counterpartyName: String,
    val promised: Money,
) {
    init {
        require(id.isNotBlank()) { "Commitment id must not be blank" }
        require(counterpartyName.isNotBlank()) { "Counterparty name must not be blank" }
        require(promised.amount > BigDecimal.ZERO) { "Promised amount must be positive" }
    }

    /**
     * Summarizes linked real movements in the commitment currency. Confirmed equivalents,
     * not newly fetched or calculated rates, are used for the totals.
     */
    fun position(events: List<DebtMovement>): DebtPosition {
        require(events.all { it.commitmentId == id }) { "Movements must belong to this commitment" }
        require(events.map { it.id }.distinct().size == events.size) { "Movement ids must be unique" }
        require(events.all { it.commitmentAmount.currency == promised.currency }) {
            "Movement equivalents must use the commitment currency"
        }

        val zero = Money.zero(promised.currency)
        val delivered = events.filter { it.kind == DebtMovementKind.DELIVERY }
            .fold(zero) { total, event -> total + event.commitmentAmount }
        val repaid = events.filter { it.kind == DebtMovementKind.REPAYMENT }
            .fold(zero) { total, event -> total + event.commitmentAmount }
        return DebtPosition(
            promised = promised,
            delivered = delivered,
            repaid = repaid,
            undelivered = if (promised > delivered) promised - delivered else zero,
            outstanding = if (delivered > repaid) delivered - repaid else zero,
            credit = if (repaid > delivered) repaid - delivered else zero,
        )
    }
}

/** Cross-currency movements retain both confirmed amounts and their confirmed rate. */
data class DebtMovement(
    val id: String,
    val commitmentId: String,
    val ledgerEntryId: String,
    val kind: DebtMovementKind,
    val actualAmount: Money,
    val commitmentAmount: Money,
    val confirmedRate: ConfirmedDebtRate? = null,
) {
    init {
        require(id.isNotBlank()) { "Movement id must not be blank" }
        require(commitmentId.isNotBlank()) { "Commitment id must not be blank" }
        require(ledgerEntryId.isNotBlank()) { "Ledger entry id must not be blank" }
        require(actualAmount.amount > BigDecimal.ZERO) { "Actual amount must be positive" }
        require(commitmentAmount.amount > BigDecimal.ZERO) { "Commitment amount must be positive" }
        if (actualAmount.currency == commitmentAmount.currency) {
            require(confirmedRate == null) { "A same-currency movement must not have an exchange rate" }
            require(actualAmount.amount.compareTo(commitmentAmount.amount) == 0) {
                "Same-currency amounts must match"
            }
        } else {
            require(confirmedRate != null) { "A cross-currency movement requires a confirmed rate" }
            require(confirmedRate.baseCurrency == actualAmount.currency &&
                confirmedRate.quoteCurrency == commitmentAmount.currency) {
                "Confirmed rate must convert actual currency to commitment currency"
            }
            val expected = confirmedRate.equivalent(actualAmount)
            require(expected.compareTo(commitmentAmount) == 0) {
                "Commitment amount must match the confirmed rate and currency rounding"
            }
        }
    }
}

enum class DebtMovementKind { DELIVERY, REPAYMENT }

/** The confirmed price of one unit of base currency in quote currency, frozen on the movement. */
data class ConfirmedDebtRate(
    val baseCurrency: CurrencyCode,
    val quoteCurrency: CurrencyCode,
    val rate: BigDecimal,
) {
    init {
        require(baseCurrency != quoteCurrency) { "Rate currencies must differ" }
        require(rate > BigDecimal.ZERO) { "Confirmed rate must be positive" }
    }

    /** Converts from the base currency using exact multiplication and one quote-currency rounding. */
    fun equivalent(actualAmount: Money): Money {
        require(actualAmount.currency == baseCurrency) { "Amount currency must match the rate base currency" }
        val exactAmount = BigDecimal.fromBigDecimal(actualAmount.amount, null)
        val exactRate = BigDecimal.fromBigDecimal(rate, null)
        return Money(exactAmount.multiply(exactRate), quoteCurrency).roundToDisplay()
    }
}

/** All amounts use the commitment currency; credit is never hidden in a negative outstanding. */
data class DebtPosition(
    val promised: Money,
    val delivered: Money,
    val repaid: Money,
    val undelivered: Money,
    val outstanding: Money,
    val credit: Money,
)
