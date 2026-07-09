package com.myfinances.onboarding.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room persistence adapter for onboarding's first-run state.
 *
 * A single-row singleton: [id] is always `0`, so every write is an upsert against
 * the same physical row (no duplicate state records are possible).
 */
@Entity(tableName = "onboarding_state")
data class OnboardingStateEntity(
    @PrimaryKey val id: Int = 0,
    @ColumnInfo(name = "base_currency") val baseCurrency: String?,
    @ColumnInfo(name = "first_run_complete") val firstRunComplete: Boolean = false,
)
