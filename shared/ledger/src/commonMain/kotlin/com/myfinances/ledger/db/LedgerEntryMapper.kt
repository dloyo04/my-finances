package com.myfinances.ledger.db

import com.myfinances.ledger.domain.CategoryAllocation
import com.myfinances.ledger.domain.DebtDirection
import com.myfinances.ledger.domain.DebtInfo
import com.myfinances.ledger.domain.DebtStatus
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
 *
 * The four `debt_*` columns are flattened from [DebtInfo] — the first fixed-arity value
 * object in this module to be flattened to multiple nullable columns (Money's flattening is
 * only a 2-primitive amount/currency pair). Because the DB row shape is not trusted, this
 * mapper defensively reconstructs the debt columns via [reconstructDebtInfo] rather than
 * assuming they line up.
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
    debtInfo = reconstructDebtInfo(
        direction = debtDirection,
        counterpartyName = debtCounterpartyName,
        status = debtStatus,
        settledAt = debtSettledAt,
    ),
)

/**
 * Defensively rebuilds a [DebtInfo] from the four flattened `debt_*` columns.
 *
 * The load-bearing read invariant is: [direction], [counterpartyName], and [status] are
 * either all null (no debt marking — returns `null`) or all non-null (a debt marking —
 * rebuilds [DebtInfo], whose own `init` re-validates [settledAt] against [status]). Any other
 * combination is a corrupt/partial row and MUST fail loudly rather than silently coerce to
 * `null` or a guessed value.
 */
private fun reconstructDebtInfo(
    direction: String?,
    counterpartyName: String?,
    status: String?,
    settledAt: Long?,
): DebtInfo? {
    val coreColumnsSet = listOf(direction, counterpartyName, status).count { it != null }
    return when (coreColumnsSet) {
        0 -> {
            check(settledAt == null) {
                "Corrupt debt columns: debt_settled_at=$settledAt is set but " +
                    "debt_direction/debt_counterparty_name/debt_status are all null"
            }
            null
        }
        3 -> DebtInfo(
            direction = DebtDirection.valueOf(requireNotNull(direction)),
            counterpartyName = requireNotNull(counterpartyName),
            status = DebtStatus.valueOf(requireNotNull(status)),
            settledAt = settledAt?.let { Instant.fromEpochMilliseconds(it) },
        )
        else -> error(
            "Corrupt debt columns: debt_direction/debt_counterparty_name/debt_status must " +
                "be all null or all non-null together, got direction=$direction, " +
                "counterpartyName=$counterpartyName, status=$status"
        )
    }
}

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
    debtDirection = debtInfo?.direction?.name,
    debtCounterpartyName = debtInfo?.counterpartyName,
    debtStatus = debtInfo?.status?.name,
    debtSettledAt = debtInfo?.settledAt?.toEpochMilliseconds(),
)
