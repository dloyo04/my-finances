package com.myfinances.exchange.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room persistence adapter for [com.myfinances.exchange.domain.ExchangeRateSource].
 *
 * [archivedAt] is stored as an ISO-8601 date string and restored via `LocalDate.parse(...)`
 * in the repository mapper.
 */
@Entity(tableName = "exchange_rate_sources")
data class ExchangeRateSourceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val note: String?,
    @ColumnInfo(name = "archived_at") val archivedAt: String?,
)
