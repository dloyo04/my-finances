package com.myfinances.onboarding.usecase

import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.repository.AccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Clock

/**
 * In-memory fake of [AccountRepository] for [SetupUseCase] tests.
 *
 * A hand-written fake, not a mocking framework, per project test conventions.
 */
class FakeAccountRepository(
    initialAccounts: List<Account> = emptyList(),
    private val throwOnCreate: Throwable? = null,
) : AccountRepository {

    private val accounts = linkedMapOf<String, Account>().apply {
        initialAccounts.forEach { put(it.id, it) }
    }

    var createCallCount: Int = 0
        private set

    override suspend fun create(account: Account) {
        throwOnCreate?.let { throw it }
        createCallCount++
        accounts[account.id] = account
    }

    override suspend fun archive(id: String) {
        val existing = accounts[id] ?: return
        accounts[id] = existing.copy(archivedAt = Clock.System.now())
    }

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
