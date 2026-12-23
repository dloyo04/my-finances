package com.nomoney.ledger.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room persistence adapter for [com.nomoney.ledger.domain.LedgerEntry].
 *
 * Instants ([occurredAt], [recordedAt], [archivedAt]) are stored as epoch milliseconds.
 * The account each posting affects is not stored here — see [PostingEntity].
 *
 * The v2-readiness fields ([v2ExternalId], [reconciliationStatus], [sourceOfEntry]) are
 * present from v1 so the schema never needs a destructive migration when v2 bank-sync
 * lands.
 *
 * [tags] was added in schema version 3 as a JSON-encoded string (default `[]`) — see the
 * module's entry mapper for the encode/decode boundary. The `debt_*` columns were added in
 * the same version and stay all-null together for entries with no debt marking.
 */
@Entity(
    tableName = "ledger_entries",
    indices = [Index("income_source_id")],
)
data class LedgerEntryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "entry_type") val entryType: String,
    @ColumnInfo(name = "occurred_at") val occurredAt: Long,
    @ColumnInfo(name = "recorded_at") val recordedAt: Long,
    val payee: String?,
    val note: String?,
    @ColumnInfo(name = "category_id") val categoryId: String?,
    @ColumnInfo(name = "income_source_id") val incomeSourceId: String?,
    @ColumnInfo(name = "v2_external_id") val v2ExternalId: String?,
    @ColumnInfo(name = "reconciliation_status") val reconciliationStatus: String,
    @ColumnInfo(name = "source_of_entry") val sourceOfEntry: String,
    @ColumnInfo(name = "recurring_occurrence_id") val recurringOccurrenceId: String?,
    @ColumnInfo(name = "archived_at") val archivedAt: Long?,
    @ColumnInfo(name = "tags", defaultValue = "[]") val tags: String = "[]",
    @ColumnInfo(name = "debt_direction") val debtDirection: String? = null,
    @ColumnInfo(name = "debt_counterparty_name") val debtCounterpartyName: String? = null,
    @ColumnInfo(name = "debt_status") val debtStatus: String? = null,
    @ColumnInfo(name = "debt_settled_at") val debtSettledAt: Long? = null,
    @ColumnInfo(name = "debt_info_known", defaultValue = "1") val debtInfoKnown: Boolean = true,
    @ColumnInfo(name = "tags_known", defaultValue = "1") val tagsKnown: Boolean = true,
)
