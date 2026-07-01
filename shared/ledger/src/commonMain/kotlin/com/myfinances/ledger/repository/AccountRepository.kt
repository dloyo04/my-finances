package com.myfinances.ledger.repository

import com.myfinances.ledger.domain.Account

/**
 * Port (interface) for persisting and retrieving [Account] records.
 *
 * This boundary lives in the domain layer; the Room-backed adapter
 * (`RoomAccountRepository`) implements it in the data layer.
 */
interface AccountRepository {

    /** Persists a new account. */
    suspend fun create(account: Account)

    /** Marks the account identified by [id] as archived (soft delete). */
    suspend fun archive(id: String)

    /** Returns every account that has not been archived. */
    suspend fun getActive(): List<Account>

    /** Returns every account, including archived ones. */
    suspend fun getAll(): List<Account>

    /** Returns the account identified by [id], or null if none exists. */
    suspend fun getById(id: String): Account?
}
