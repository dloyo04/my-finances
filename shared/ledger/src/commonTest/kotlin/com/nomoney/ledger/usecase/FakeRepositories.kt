package com.nomoney.ledger.usecase

import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Clock

/**
 * In-memory fake of [AccountRepository] for use-case unit tests.
 *
 * A hand-written fake, not a mocking framework, per project test conventions.
 */
class FakeAccountRepository(
    initialAccounts: List<Account> = emptyList(),
) : AccountRepository {

    private val accounts = linkedMapOf<String, Account>().apply {
        initialAccounts.forEach { put(it.id, it) }
    }

    override suspend fun create(account: Account) {
        accounts[account.id] = account
    }

    override suspend fun updateSafely(expected: Account, proposed: Account): Boolean {
        if (expected.id != proposed.id || accounts[expected.id] != expected) return false
        // This fake has no posting history to establish that a currency change is safe.
        if (expected.currency != proposed.currency) return false
        update(proposed)
        return true
    }

    override suspend fun archive(id: String) {
        val existing = accounts[id] ?: return
        accounts[id] = existing.copy(archivedAt = Clock.System.now())
    }

    // archiveIfNotLastActive is deliberately not overridden: the port's default now matches
    // RoomAccountRepository's contract, and duplicating it here is what let this fake and
    // the other five drift apart in the first place.

    override fun getActive(): Flow<List<Account>> =
        flowOf(accounts.values.filter { it.archivedAt == null })

    override fun getAll(): Flow<List<Account>> =
        flowOf(accounts.values.toList())

    // Mirrors RoomAccountRepository: update is backed by Room's @Update, which touches zero
    // rows when the id is unknown and never inserts. Pinned by RoomAccountRepositoryTest.
    override suspend fun update(account: Account) {
        if (accounts.containsKey(account.id)) {
            accounts[account.id] = account
        }
    }

    override suspend fun getById(id: String): Account? = accounts[id]
}

/**
 * In-memory fake of [LedgerEntryRepository] for use-case unit tests.
 */
class FakeLedgerEntryRepository(
    initialEntries: List<LedgerEntry> = emptyList(),
) : LedgerEntryRepository {

    private val entries = linkedMapOf<String, LedgerEntry>().apply {
        initialEntries.forEach { put(it.id, it) }
    }

    override suspend fun saveEntry(entry: LedgerEntry) {
        entries[entry.id] = entry
    }

    // Mirrors RoomLedgerEntryRepository: update replaces a *stored* entry. An unknown id
    // matches no row and its postings then violate the ledger_entry_id foreign key, so the
    // real write throws and stores nothing. Pinned by RoomLedgerEntryRepositoryTest.
    override suspend fun update(entry: LedgerEntry) {
        check(entries.containsKey(entry.id)) { "cannot update unknown entry ${entry.id}" }
        entries[entry.id] = entry
    }

    override suspend fun softDelete(id: String) {
        val existing = entries[id] ?: return
        entries[id] = existing.copy(archivedAt = Clock.System.now())
    }

    override suspend fun getById(id: String): LedgerEntry? = entries[id]

    override fun getByAccount(accountId: String): Flow<List<LedgerEntry>> =
        flowOf(entries.values.filter { entry -> entry.postings.any { it.accountId == accountId } })

    override fun getAll(): Flow<List<LedgerEntry>> = flowOf(entries.values.toList())

    override suspend fun hasActiveEntriesForIncomeSource(incomeSourceId: String): Boolean =
        entries.values.any { it.incomeSourceId == incomeSourceId && it.archivedAt == null }
}
