package com.myfinances.ledger.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room persistence adapter for [com.myfinances.ledger.domain.CategoryAllocation].
 *
 * Mirrors [PostingEntity]'s FK/CASCADE/string-PK/full-precision-amount pattern: deleting a
 * [LedgerEntryEntity] reaps its allocations, and [amount] is stored as a full-precision
 * string restored via `BigDecimal.parseString(...)` in the mapper.
 *
 * There is no FK to a categories table because categories live in a separate module's own
 * database — the same reason [PostingEntity] stores `account_id` as a bare string.
 */
@Entity(
    tableName = "category_allocation",
    indices = [Index("ledger_entry_id"), Index("category_id")],
    foreignKeys = [
        ForeignKey(
            entity = LedgerEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["ledger_entry_id"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
)
data class CategoryAllocationEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "ledger_entry_id") val ledgerEntryId: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    val amount: String,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
)
