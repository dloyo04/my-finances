package com.myfinances.ledger.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Sentinel entity that satisfies Room's requirement of at least one @Entity in @Database.
 *
 * This entity will be removed and replaced by real domain entities in T-024 (PR-2).
 * It holds no business data — it exists only to bootstrap the Room schema in PR-0.
 */
@Entity(tableName = "schema_version")
data class SchemaVersionEntity(
    @PrimaryKey val id: Int = 1,
    val version: String = "1.0.0"
)
