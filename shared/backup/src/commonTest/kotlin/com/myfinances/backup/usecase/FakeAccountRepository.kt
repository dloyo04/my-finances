package com.myfinances.backup.usecase

import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.repository.AccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Clock

/** In-memory fake of [AccountRepository] for backup-module unit tests. */
class FakeAccountRepository(
    initialAccounts: List<Account> = emptyList(),
) : AccountRepository {

    private val accounts = linkedMapOf<String, Account>().apply {
        initialAccounts.forEach { put(it.id, it) }
    }

    override suspend fun create(account: Account) {
        accounts[account.id] = account
    }

    override suspend fun archive(id: String) {
        val existing = accounts[id] ?: return
        accounts[id] = existing.copy(archivedAt = Clock.System.now())
    }

    override fun getActive(): Flow<List<Account>> =
        flowOf(accounts.values.filter { it.archivedAt == null })

    override fun getAll(): Flow<List<Account>> = flowOf(accounts.values.toList())

    // Mirrors RoomAccountRepository: update is backed by Room's @Update, which touches zero
    // rows when the id is unknown and never inserts. Pinned by RoomAccountRepositoryTest.
    override suspend fun update(account: Account) {
        if (accounts.containsKey(account.id)) {
            accounts[account.id] = account
        }
    }

    override suspend fun getById(id: String): Account? = accounts[id]
}
