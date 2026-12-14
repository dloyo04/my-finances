package com.myfinances.ledger.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles WHERE is_archived = 0 ORDER BY CASE WHEN id = 'profile-personal' THEN 0 ELSE 1 END, name ASC")
    fun getActive(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles ORDER BY CASE WHEN id = 'profile-personal' THEN 0 ELSE 1 END, name ASC")
    fun getAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles WHERE id = :id")
    suspend fun getById(id: String): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(profile: ProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: ProfileEntity)

    @Update
    suspend fun update(profile: ProfileEntity)

    @Query("UPDATE profiles SET is_archived = 1 WHERE id = :id AND id != 'profile-personal'")
    suspend fun archive(id: String)
}
