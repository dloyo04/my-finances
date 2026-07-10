package com.myfinances.onboarding.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/**
 * Room data access object for [OnboardingStateEntity].
 *
 * [upsert] uses `onConflict = REPLACE` so re-running setup with a new value simply
 * overwrites the singleton row instead of erroring on the fixed primary key.
 */
@Dao
interface OnboardingStateDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: OnboardingStateEntity)

    @Query("SELECT * FROM onboarding_state WHERE id = 0")
    suspend fun get(): OnboardingStateEntity?
}
