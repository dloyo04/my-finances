package com.myfinances.backup.data.mapper

import com.myfinances.backup.data.dto.AccountDto
import com.myfinances.backup.data.dto.CategoryAllocationDto
import com.myfinances.backup.data.dto.LedgerEntryDto
import com.myfinances.backup.data.dto.PostingDto
import com.myfinances.backup.data.dto.toDomain
import com.myfinances.backup.data.dto.toDto
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.domain.CategoryAllocation
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.ledger.domain.ReconciliationStatus
import com.myfinances.ledger.domain.SourceOfEntry
import com.myfinances.money.CurrencyCode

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
