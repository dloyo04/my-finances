package com.myfinances.ledger.repository

import com.myfinances.ledger.domain.LedgerEntry
import kotlinx.coroutines.flow.Flow

/**
 * Port (interface) for persisting and retrieving [LedgerEntry] records together with
 * their postings.
 *
 * A [LedgerEntry] already carries its own [LedgerEntry.postings], so saving or updating
 * an entry always writes the entry row and all of its posting rows together.
 *
 * Persisting a transfer (an entry with two postings) is always atomic: either the entry
 * and both postings are written, or none of them are. The Room adapter
 * (`RoomLedgerEntryRepository`) implements this with a single database transaction.
 */
interface LedgerEntryRepository {

    /** Persists a new entry and all of its postings in a single atomic write. */
    suspend fun saveEntry(entry: LedgerEntry)

    /** Replaces the stored entry and its postings with the given values, atomically. */
    suspend fun update(entry: LedgerEntry)

    /** Marks the entry identified by [id] as archived (soft delete). Postings are kept. */
    suspend fun softDelete(id: String)

    /** Returns the entry identified by [id] together with its postings, or null. */
    suspend fun getById(id: String): LedgerEntry?

    /** Reactive stream of every entry that has a posting on [accountId], newest first. */
    fun getByAccount(accountId: String): Flow<List<LedgerEntry>>

    /** Reactive stream of every entry, newest first. */
    fun getAll(): Flow<List<LedgerEntry>>

    /**
     * Whether any non-archived entry is attributed to [incomeSourceId].
     *
     * A soft-deleted entry (`archivedAt != null`) never counts: its history was archived on
     * purpose, and it should not keep a source pinned to a re-merge warning it no longer earns.
     */
    suspend fun hasActiveEntriesForIncomeSource(incomeSourceId: String): Boolean
}
