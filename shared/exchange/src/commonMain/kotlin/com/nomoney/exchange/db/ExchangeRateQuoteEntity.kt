package com.nomoney.exchange.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room persistence adapter for [com.nomoney.exchange.domain.ExchangeRateQuote].
 *
 * [rate] is stored as a full-precision string and restored via `BigDecimal.parseString(...)`
 * in the repository mapper — never rounded or truncated. [effectiveDate] is stored as an
 * ISO-8601 date string.
 *
 * The unique index on ([sourceId], [baseCurrency], [quoteCurrency], [effectiveDate])
 * enforces the "at most one quote per source+pair+date" invariant at the database level:
 * inserting a new row for the same key triggers the DAO's `OnConflictStrategy.REPLACE`,
 * which deletes the old row and inserts the new one — same-day re-entry overwrites, it
 * never silently duplicates or throws.
 */
@Entity(
    tableName = "exchange_rate_quotes",
    indices = [
        Index(
            value = ["source_id", "base_currency", "quote_currency", "effective_date"],
            unique = true,
        ),
    ],
    foreignKeys = [
        ForeignKey(
            entity = ExchangeRateSourceEntity::class,
            parentColumns = ["id"],
            childColumns = ["source_id"],
            onDelete = ForeignKey.NO_ACTION,
        ),
    ],
)
data class ExchangeRateQuoteEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "source_id") val sourceId: String,
    @ColumnInfo(name = "base_currency") val baseCurrency: String,
    @ColumnInfo(name = "quote_currency") val quoteCurrency: String,
    val rate: String,
    @ColumnInfo(name = "effective_date") val effectiveDate: String,
    @ColumnInfo(name = "actual_source_id") val actualSourceId: String? = null,
    @ColumnInfo(name = "verified_at") val verifiedAt: String? = null,
)
