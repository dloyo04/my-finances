package com.myfinances.sources.repository

import com.myfinances.sources.domain.IncomeSource
import kotlinx.coroutines.flow.Flow

/**
 * Port (interface) for persisting and retrieving [IncomeSource] records.
 *
 * This boundary lives in the domain layer; the Room-backed adapter
 * (`RoomIncomeSourceRepository`) implements it in the data layer.
 */
interface IncomeSourceRepository {

    /** Persists a new income source. */
    suspend fun create(source: IncomeSource)

    /** Persists changes to an existing income source (rename, retoggle, restyle). */
    suspend fun update(source: IncomeSource)

    /** Marks the income source identified by [id] as archived (soft delete). */
    suspend fun archive(id: String)

    /** Returns the income source identified by [id], or null if none exists. */
    suspend fun getById(id: String): IncomeSource?

    /** Reactive stream of every income source that has not been archived. */
    fun getActive(): Flow<List<IncomeSource>>

    /** Reactive stream of every income source, including archived ones. */
    fun getAll(): Flow<List<IncomeSource>>
}
