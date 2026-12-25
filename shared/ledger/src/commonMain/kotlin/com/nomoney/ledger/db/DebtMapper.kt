package com.nomoney.ledger.db

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.ledger.domain.ConfirmedDebtRate
import com.nomoney.ledger.domain.DebtCommitment
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.ledger.domain.DebtMovementKind
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money

fun DebtCommitmentEntity.toDomain(): DebtCommitment = DebtCommitment(
    id = id,
    direction = DebtDirection.valueOf(direction),
    counterpartyName = counterpartyName,
    promised = Money(BigDecimal.parseString(promisedAmount), CurrencyCode(currencyCode)),
)

fun DebtCommitment.toEntity(profileId: String, revision: Long = 0, archivedAt: Long? = null): DebtCommitmentEntity =
    DebtCommitmentEntity(id, profileId, direction.name, counterpartyName, promised.amount.toStringExpanded(), promised.currency.value, revision, archivedAt)

fun DebtMovementEntity.toDomain(): DebtMovement {
    val rateFields = listOf(rateBaseCurrency, rateQuoteCurrency, confirmedRate)
    require(rateFields.all { it == null } || rateFields.all { it != null }) { "Incomplete confirmed rate" }
    val rate = confirmedRate?.let {
        ConfirmedDebtRate(CurrencyCode(requireNotNull(rateBaseCurrency)), CurrencyCode(requireNotNull(rateQuoteCurrency)), BigDecimal.parseString(it))
    }
    return DebtMovement(
        id, commitmentId, ledgerEntryId, DebtMovementKind.valueOf(kind),
        Money(BigDecimal.parseString(actualAmount), CurrencyCode(actualCurrency)),
        Money(BigDecimal.parseString(commitmentAmount), CurrencyCode(commitmentCurrency)), rate,
    )
}

fun DebtMovement.toEntity(revision: Long = 0): DebtMovementEntity = DebtMovementEntity(
    id, commitmentId, ledgerEntryId, kind.name,
    actualAmount.amount.toStringExpanded(), actualAmount.currency.value,
    commitmentAmount.amount.toStringExpanded(), commitmentAmount.currency.value,
    confirmedRate?.baseCurrency?.value, confirmedRate?.quoteCurrency?.value,
    confirmedRate?.rate?.toStringExpanded(), revision,
)
