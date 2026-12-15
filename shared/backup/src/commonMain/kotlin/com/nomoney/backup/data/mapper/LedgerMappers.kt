package com.nomoney.backup.data.mapper

import com.nomoney.backup.data.dto.AccountDto
import com.nomoney.backup.data.dto.CategoryAllocationDto
import com.nomoney.backup.data.dto.LedgerEntryDto
import com.nomoney.backup.data.dto.PostingDto
import com.nomoney.backup.data.dto.ProfileDto
import com.nomoney.backup.data.dto.toDomain
import com.nomoney.backup.data.dto.toDto
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.ledger.domain.CategoryAllocation
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Posting
import com.nomoney.ledger.domain.Profile
import com.nomoney.ledger.domain.ReconciliationStatus
import com.nomoney.ledger.domain.SourceOfEntry
import com.nomoney.money.CurrencyCode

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
)
