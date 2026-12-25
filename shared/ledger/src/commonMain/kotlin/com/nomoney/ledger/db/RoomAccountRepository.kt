package com.nomoney.ledger.db

import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.repository.AccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/**
 * Room-backed adapter for [AccountRepository], delegating to [AccountDao].
 *
 * Archiving is a soft delete: it sets `archivedAt` to the current instant rather than
 * removing the row, so archived accounts remain visible to [getAll] and to any
 * [com.nomoney.ledger.domain.LedgerEntry] that still references them.
 */
class RoomAccountRepository(
    private val accountDao: AccountDao,
) : AccountRepository {

    override suspend fun create(account: Account) {
        accountDao.insert(account.toEntity())
    }

    override suspend fun archive(id: String) {
        accountDao.archive(id, Clock.System.now().toEpochMilliseconds())
    }

    override suspend fun archiveIfNotLastActive(id: String): Boolean {
        val rows = accountDao.archiveIfNotLastActive(id, Clock.System.now().toEpochMilliseconds())
        return rows > 0
    }

    override fun getActive(): Flow<List<Account>> =
        accountDao.getActive().map { accounts -> accounts.map { it.toDomain() } }

    override fun getAll(): Flow<List<Account>> =
        accountDao.getAll().map { accounts -> accounts.map { it.toDomain() } }

    override suspend fun update(account: Account) {
        val existing = accountDao.getById(account.id) ?: return
        check(accountDao.updateSafely(existing, account.toEntity())) { "Account changed or currency change is unsafe" }
    }

    override suspend fun updateSafely(expected: Account, proposed: Account): Boolean =
        accountDao.updateSafely(expected.toEntity(), proposed.toEntity())

    override suspend fun getById(id: String): Account? =
        accountDao.getById(id)?.toDomain()
}
