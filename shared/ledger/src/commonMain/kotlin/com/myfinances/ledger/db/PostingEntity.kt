package com.myfinances.ledger.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room persistence adapter for [com.myfinances.ledger.domain.Posting].
 *
 * [amount] is stored as a full-precision string (see [AccountEntity] for the same
 * convention) and restored via `BigDecimal.parseString(...)` in the repository mapper.
 *
 * Indices on [ledgerEntryId] and [accountId] support the DAO's lookup queries
 * (`getByEntry`, `getByAccount`) without a full table scan.
 */
@Entity(
    tableName = "postings",
    indices = [Index("ledger_entry_id"), Index("account_id")],
    foreignKeys = [
        ForeignKey(
            entity = LedgerEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["ledger_entry_id"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
)
data class PostingEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "ledger_entry_id") val ledgerEntryId: String,
    @ColumnInfo(name = "account_id") val accountId: String,
    val amount: String,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
)
