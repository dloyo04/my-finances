package com.myfinances.ledger.db

import com.myfinances.ledger.domain.CategoryAllocation
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.ledger.domain.ReconciliationStatus
import com.myfinances.ledger.domain.SourceOfEntry
import kotlinx.datetime.Instant
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Converts a persisted [LedgerEntryEntity] and its [postings]/[categoryAllocations] back
 * into the domain [LedgerEntry] they represent.
 *
 * [postings] must be the full set of [PostingEntity] rows for this entry, already
 * converted to domain [Posting] objects (see [PostingEntity.toDomain]). [categoryAllocations]
 * defaults to empty for the common single-category entry.
 *
 * [LedgerEntryEntity.tags] is a JSON-encoded string column; it is decoded here into the
 * domain's `List<String>` and encoded back on [LedgerEntry.toEntity] — no `@TypeConverter`,
 * consistent with how every other non-primitive field in this module is hand-mapped.
 */
fun LedgerEntryEntity.toDomain(
    postings: List<Posting>,
    categoryAllocations: List<CategoryAllocation> = emptyList(),
): LedgerEntry = LedgerEntry(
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
    categoryAllocations = categoryAllocations,
    tags = Json.decodeFromString(tags),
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
    tags = Json.encodeToString(tags),
)
