package com.myfinances.ledger.db

import androidx.room.Entity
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
    indices = [Index("ledgerEntryId"), Index("accountId")],
)
data class PostingEntity(
    @PrimaryKey val id: String,
    val ledgerEntryId: String,
    val accountId: String,
    val amount: String,
    val currencyCode: String,
)
