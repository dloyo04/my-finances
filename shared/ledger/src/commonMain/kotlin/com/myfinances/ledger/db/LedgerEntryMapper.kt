package com.myfinances.ledger.db

import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.ledger.domain.ReconciliationStatus
import com.myfinances.ledger.domain.SourceOfEntry
import kotlinx.datetime.Instant

/**
 * Converts a persisted [LedgerEntryEntity] and its [postings] back into the domain
 * [LedgerEntry] they represent.
 *
 * [postings] must be the full set of [PostingEntity] rows for this entry, already
 * converted to domain [Posting] objects (see [PostingEntity.toDomain]).
 */
fun LedgerEntryEntity.toDomain(postings: List<Posting>): LedgerEntry = LedgerEntry(
    id = id,
    entryType = EntryType.valueOf(entryType),
    postings = postings,
    occurredAt = Instant.fromEpochMilliseconds(occurredAt),
    recordedAt = Instant.fromEpochMilliseconds(recordedAt),
    payee = payee,
    note = note,
    categoryId = categoryId,
    incomeSourceId = incomeSourceId,
    externalId = v2ExternalId,
    reconciliationStatus = ReconciliationStatus.valueOf(reconciliationStatus),
    sourceOfEntry = SourceOfEntry.valueOf(sourceOfEntry),
    recurringOccurrenceId = recurringOccurrenceId,
    archivedAt = archivedAt?.let { Instant.fromEpochMilliseconds(it) },
)

/**
 * Converts a domain [LedgerEntry] into its Room persistence adapter.
 *
 * The entry's postings are mapped separately (see [Posting.toEntity]) since they are
 * stored in their own table.
 */
fun LedgerEntry.toEntity(): LedgerEntryEntity = LedgerEntryEntity(
    id = id,
    entryType = entryType.name,
    occurredAt = occurredAt.toEpochMilliseconds(),
    recordedAt = recordedAt.toEpochMilliseconds(),
    payee = payee,
    note = note,
    categoryId = categoryId,
    incomeSourceId = incomeSourceId,
    v2ExternalId = externalId,
    reconciliationStatus = reconciliationStatus.name,
    sourceOfEntry = sourceOfEntry.name,
    recurringOccurrenceId = recurringOccurrenceId,
    archivedAt = archivedAt?.toEpochMilliseconds(),
)
