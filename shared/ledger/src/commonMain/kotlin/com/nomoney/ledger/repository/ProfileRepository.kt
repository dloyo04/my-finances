package com.nomoney.ledger.repository

import com.nomoney.ledger.domain.Profile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    fun getActive(): Flow<List<Profile>>
    fun getAll(): Flow<List<Profile>>
    suspend fun getById(id: String): Profile?
    suspend fun create(profile: Profile)
    suspend fun update(profile: Profile)
    suspend fun archive(id: String)
    suspend fun ensureDefaultProfile()
}
