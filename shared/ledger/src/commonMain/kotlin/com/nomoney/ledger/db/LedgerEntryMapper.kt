package com.nomoney.ledger.db

import com.nomoney.ledger.domain.CategoryAllocation
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtInfo
import com.nomoney.ledger.domain.DebtStatus
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Posting
import com.nomoney.ledger.domain.ReconciliationStatus
import com.nomoney.ledger.domain.SourceOfEntry
import kotlin.time.Instant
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
): LedgerEntry = buildLedgerEntry(
    postings = postings,
    categoryAllocations = categoryAllocations,
    debtInfo = reconstructDebtInfo(
        direction = debtDirection,
        counterpartyName = debtCounterpartyName,
        status = debtStatus,
        settledAt = debtSettledAt,
    ),
)

/**
 * Lenient counterpart to [toDomain]: isolates a single corrupted row's debt columns
 * instead of throwing through the whole call. Used by the repository's `Flow`-returning
 * read path ([RoomLedgerEntryRepository.getAll]/[RoomLedgerEntryRepository.getByAccount]),
 * where one bad row must not take down the dashboard, entry list, and every report by
 * failing the entire `Flow<List<LedgerEntry>>`.
 *
 * When [reconstructDebtInfo] rejects this row's `debt_*` columns as corrupt, the entry is
 * still returned in full — with `debtInfo = null` — because the entry's monetary amount
 * (its postings) must still appear in totals; only that row's debt classification is
 * sacrificed. Since the caller cannot tell afterwards that the row was damaged,
 * [onCorruptDebtInfo] is the only trace it happened and is required: commonMain has no
 * logging facility of its own, so where the report goes is the caller's to decide — the
 * repository routes it to a [com.nomoney.ledger.diagnostics.DataCorruptionReporter] the
 * platform binds.
 */
fun LedgerEntryEntity.toDomainOrRecover(
    postings: List<Posting>,
    categoryAllocations: List<CategoryAllocation> = emptyList(),
    onCorruptDebtInfo: (String) -> Unit,
): LedgerEntry {
    val debtInfo = try {
        reconstructDebtInfo(
            direction = debtDirection,
            counterpartyName = debtCounterpartyName,
            status = debtStatus,
            settledAt = debtSettledAt,
        )
    } catch (e: IllegalStateException) {
        onCorruptDebtInfo(corruptionMessage(e))
        null
    } catch (e: IllegalArgumentException) {
        onCorruptDebtInfo(corruptionMessage(e))
        null
    }
    return buildLedgerEntry(postings, categoryAllocations, debtInfo)
}

private fun LedgerEntryEntity.corruptionMessage(cause: Throwable): String =
    "Corrupt debt columns for ledger entry '$id', recovering with debtInfo=null: ${cause.message}"

private fun LedgerEntryEntity.buildLedgerEntry(
    postings: List<Posting>,
    categoryAllocations: List<CategoryAllocation>,
    debtInfo: DebtInfo?,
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
    debtInfo = debtInfo,
    debtInfoKnown = debtInfoKnown,
    tagsKnown = tagsKnown,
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
    val coreColumns = listOf(direction, counterpartyName, status)
    val coreColumnsSet = coreColumns.count { it != null }
    return when (coreColumnsSet) {
        0 -> {
            check(settledAt == null) {
                "Corrupt debt columns: debt_settled_at=$settledAt is set but " +
                    "debt_direction/debt_counterparty_name/debt_status are all null"
            }
            null
        }
        coreColumns.size -> DebtInfo(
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
    debtInfoKnown = debtInfoKnown,
    tagsKnown = tagsKnown,
)
