package com.myfinances.onboarding.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/**
 * Room data access object for [OnboardingStateEntity].
 *
 * [upsert] uses `onConflict = REPLACE` so re-running setup with a new value simply
 * overwrites the singleton row instead of erroring on the fixed primary key.
 *
 * [persistBaseCurrency] and [markSetupComplete] each read the current row and write back a
 * merged copy so that persisting the base currency doesn't clobber an already-set completion
 * flag and vice versa. Both are `@Transaction`-wrapped so that read-then-write pair is atomic:
 * two interleaved calls can't race and silently lose one of the writes.
 */
@Dao
abstract class OnboardingStateDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(state: OnboardingStateEntity)

    @Query("SELECT * FROM onboarding_state WHERE id = 0")
    abstract suspend fun get(): OnboardingStateEntity?

    @Transaction
    open suspend fun persistBaseCurrency(code: String) {
        val existing = get()
        upsert(
            OnboardingStateEntity(
                baseCurrency = code,
                firstRunComplete = existing?.firstRunComplete ?: false,
            ),
        )
    }

    @Transaction
    open suspend fun markSetupComplete() {
        val existing = get()
        upsert(
            OnboardingStateEntity(
                baseCurrency = existing?.baseCurrency,
                firstRunComplete = true,
            ),
        )
    }
}
