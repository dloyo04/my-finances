package com.nomoney.backup.data.mapper

import com.nomoney.backup.data.dto.AccountDto
import com.nomoney.backup.data.dto.CategoryAllocationDto
import com.nomoney.backup.data.dto.ConfirmedDebtRateDto
import com.nomoney.backup.data.dto.DebtCommitmentDto
import com.nomoney.backup.data.dto.DebtInfoDto
import com.nomoney.backup.data.dto.DebtMovementDto
import com.nomoney.backup.data.dto.LedgerEntryDto
import com.nomoney.backup.data.dto.PostingDto
import com.nomoney.backup.data.dto.ProfileDto
import com.nomoney.backup.data.dto.toDomain
import com.nomoney.backup.data.dto.toDto
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.ledger.domain.CategoryAllocation
import com.nomoney.ledger.domain.ConfirmedDebtRate
import com.nomoney.ledger.domain.DebtCommitment
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtInfo
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.ledger.domain.DebtMovementKind
import com.nomoney.ledger.domain.DebtStatus
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Posting
import com.nomoney.ledger.domain.Profile
import com.nomoney.ledger.domain.ReconciliationStatus
import com.nomoney.ledger.domain.SourceOfEntry
import com.nomoney.ledger.repository.StoredDebtCommitment
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money

fun Profile.toDto(): ProfileDto = ProfileDto(
    id = id,
    name = name,
    icon = icon,
    defaultCurrency = defaultCurrency.value,
    isArchived = isArchived,
)

fun ProfileDto.toDomain(): Profile = Profile(
    id = id,
    name = name,
    icon = icon,
    defaultCurrency = CurrencyCode(defaultCurrency),
    isArchived = isArchived,
)

fun Account.toDto(): AccountDto = AccountDto(
    id = id,
    name = name,
    accountType = accountType.name,
    currency = currency.value,
    openingBalance = openingBalance.toDto(),
    openingDate = openingDate,
    archivedAt = archivedAt,
    v2BankInstitutionId = v2BankInstitutionId,
    v2BankAccountId = v2BankAccountId,
    profileId = profileId,
    displayCurrency = displayCurrency?.value,
)

fun AccountDto.toDomain(): Account = Account(
    id = id,
    name = name,
    accountType = AccountType.valueOf(accountType),
    currency = CurrencyCode(currency),
    openingBalance = openingBalance.toDomain(),
    openingDate = openingDate,
    archivedAt = archivedAt,
    v2BankInstitutionId = v2BankInstitutionId,
    v2BankAccountId = v2BankAccountId,
    profileId = profileId,
    displayCurrency = displayCurrency?.let(::CurrencyCode),
)

fun Posting.toDto(): PostingDto = PostingDto(
    id = id,
    ledgerEntryId = ledgerEntryId,
    accountId = accountId,
    amount = amount,
    currency = currency.value,
)

fun PostingDto.toDomain(): Posting = Posting(
    id = id,
    ledgerEntryId = ledgerEntryId,
    accountId = accountId,
    amount = amount,
    currency = CurrencyCode(currency),
)

fun CategoryAllocation.toDto(): CategoryAllocationDto = CategoryAllocationDto(
    categoryId = categoryId,
    amount = amount.toDto(),
)

fun CategoryAllocationDto.toDomain(): CategoryAllocation = CategoryAllocation(
    categoryId = categoryId,
    amount = amount.toDomain(),
)

fun DebtInfo.toDto(): DebtInfoDto = DebtInfoDto(
    direction = direction.name,
    counterpartyName = counterpartyName,
    status = status.name,
    settledAt = settledAt,
)

fun DebtInfoDto.toDomain(): DebtInfo = DebtInfo(
    direction = DebtDirection.valueOf(direction),
    counterpartyName = counterpartyName,
    status = DebtStatus.valueOf(status),
    settledAt = settledAt,
)

fun LedgerEntry.toDto(): LedgerEntryDto = LedgerEntryDto(
    id = id,
    entryType = entryType.name,
    postings = postings.map { it.toDto() },
    occurredAt = occurredAt,
    recordedAt = recordedAt,
    payee = payee,
    note = note,
    categoryId = categoryId,
    incomeSourceId = incomeSourceId,
    externalId = externalId,
    reconciliationStatus = reconciliationStatus.name,
    sourceOfEntry = sourceOfEntry.name,
    recurringOccurrenceId = recurringOccurrenceId,
    archivedAt = archivedAt,
    categoryAllocations = categoryAllocations.map { it.toDto() },
    tags = tags.takeIf { tagsKnown || it.isNotEmpty() },
    debtInfo = debtInfo?.toDto(),
    debtInfoKnown = debtInfoKnown || debtInfo != null,
)

fun LedgerEntryDto.toDomain(): LedgerEntry = LedgerEntry(
    id = id,
    entryType = EntryType.valueOf(entryType),
    postings = postings.map { it.toDomain() },
    occurredAt = occurredAt,
    recordedAt = recordedAt,
    payee = payee,
    note = note,
    categoryId = categoryId,
    incomeSourceId = incomeSourceId,
    externalId = externalId,
    reconciliationStatus = ReconciliationStatus.valueOf(reconciliationStatus),
    sourceOfEntry = SourceOfEntry.valueOf(sourceOfEntry),
    recurringOccurrenceId = recurringOccurrenceId,
    archivedAt = archivedAt,
    categoryAllocations = categoryAllocations.map { it.toDomain() },
    tags = tags.orEmpty(),
    tagsKnown = tags != null,
    debtInfo = debtInfo?.toDomain(),
    debtInfoKnown = debtInfoKnown,
)

fun StoredDebtCommitment.toDto(): DebtCommitmentDto = DebtCommitmentDto(
    id = commitment.id,
    profileId = profileId,
    direction = commitment.direction.name,
    counterpartyName = commitment.counterpartyName,
    promisedAmount = commitment.promised.amount,
    currency = commitment.promised.currency.value,
    revision = revision,
    archivedAt = archivedAt,
)

fun DebtCommitmentDto.toDomain(): StoredDebtCommitment {
    require(profileId.isNotBlank()) { "Commitment profileId must not be blank" }
    require(revision >= 0L) { "Commitment revision must not be negative" }
    return StoredDebtCommitment(
        profileId = profileId,
        commitment = DebtCommitment(
            id = id,
            direction = DebtDirection.valueOf(direction),
            counterpartyName = counterpartyName,
            promised = Money(promisedAmount, CurrencyCode(currency)),
        ),
        revision = revision,
        archivedAt = archivedAt,
    )
}

fun ConfirmedDebtRate.toDto(): ConfirmedDebtRateDto = ConfirmedDebtRateDto(
    baseCurrency = baseCurrency.value,
    quoteCurrency = quoteCurrency.value,
    rate = rate,
)

fun ConfirmedDebtRateDto.toDomain(): ConfirmedDebtRate = ConfirmedDebtRate(
    baseCurrency = CurrencyCode(baseCurrency),
    quoteCurrency = CurrencyCode(quoteCurrency),
    rate = rate,
)

fun DebtMovement.toDto(): DebtMovementDto = DebtMovementDto(
    id = id,
    commitmentId = commitmentId,
    ledgerEntryId = ledgerEntryId,
    kind = kind.name,
    actualAmount = actualAmount.toDto(),
    commitmentAmount = commitmentAmount.toDto(),
    confirmedRate = confirmedRate?.toDto(),
)

fun DebtMovementDto.toDomain(): DebtMovement = DebtMovement(
    id = id,
    commitmentId = commitmentId,
    ledgerEntryId = ledgerEntryId,
    kind = DebtMovementKind.valueOf(kind),
    actualAmount = actualAmount.toDomain(),
    commitmentAmount = commitmentAmount.toDomain(),
    confirmedRate = confirmedRate?.toDomain(),
)
