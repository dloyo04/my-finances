package com.myfinances.ledger.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room persistence adapter for [com.myfinances.ledger.domain.LedgerEntry].
 *
 * Instants ([occurredAt], [recordedAt], [archivedAt]) are stored as epoch milliseconds.
 * The account each posting affects is not stored here — see [PostingEntity].
 *
 * The v2-readiness fields ([v2ExternalId], [reconciliationStatus], [sourceOfEntry]) are
 * present from v1 so the schema never needs a destructive migration when v2 bank-sync
 * lands.
 */
@Entity(tableName = "ledger_entries")
data class LedgerEntryEntity(
    @PrimaryKey val id: String,
    val entryType: String,
    val occurredAt: Long,
    val recordedAt: Long,
    val payee: String?,
    val note: String?,
    val categoryId: String?,
    val incomeSourceId: String?,
    @ColumnInfo(name = "v2_external_id") val v2ExternalId: String?,
    @ColumnInfo(name = "reconciliation_status") val reconciliationStatus: String,
    @ColumnInfo(name = "source_of_entry") val sourceOfEntry: String,
    val recurringOccurrenceId: String?,
    val archivedAt: Long?,
)
