package com.nomoney.ledger.repository

import com.nomoney.ledger.domain.Account
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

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

    /**
     * Atomically archives [id] unless doing so would leave zero active accounts.
     *
     * The default implementation is a plain check-then-act and is only safe for
     * single-threaded test doubles; [com.nomoney.ledger.db.RoomAccountRepository]
     * overrides this with a single atomic SQL statement to close the TOCTOU race for
     * real, potentially concurrent callers.
     *
     * @return true if [id] was archived, false if it was the last active account (or
     * didn't exist / was already archived).
     */
    suspend fun archiveIfNotLastActive(id: String): Boolean {
        val active = getActive().first()
        // An unknown or already-archived id is absent from the active set. Both must be
        // rejected before archiving: falling through would report a success that never
        // happened, and would rewrite an already-archived account's archivedAt, destroying
        // the original soft-delete timestamp.
        if (active.none { it.id == id }) return false
        if (active.size <= 1) return false
        archive(id)
        return true
    }

    /** Reactive stream of every account that has not been archived. */
    fun getActive(): Flow<List<Account>>

    /** Reactive stream of every account, including archived ones. */
    fun getAll(): Flow<List<Account>>

    /** Updates an existing account. */
    suspend fun update(account: Account)

    /** Atomically replaces an unchanged snapshot only when the currency change is safe. */
    suspend fun updateSafely(expected: Account, proposed: Account): Boolean = false

    /** Returns the account identified by [id], or null if none exists. */
    suspend fun getById(id: String): Account?
}
