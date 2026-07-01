package com.myfinances.ledger.db

import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.repository.AccountRepository
import kotlinx.datetime.Clock

/**
 * Room-backed adapter for [AccountRepository], delegating to [AccountDao].
 *
 * Archiving is a soft delete: it sets `archivedAt` to the current instant rather than
 * removing the row, so archived accounts remain visible to [getAll] and to any
 * [com.myfinances.ledger.domain.LedgerEntry] that still references them.
 */
class RoomAccountRepository(
    private val accountDao: AccountDao,
) : AccountRepository {

    override suspend fun create(account: Account) {
        accountDao.insert(account.toEntity())
    }

    override suspend fun archive(id: String) {
        val existing = accountDao.getById(id) ?: return
        accountDao.update(existing.copy(archivedAt = Clock.System.now().toEpochMilliseconds()))
    }

    override suspend fun getActive(): List<Account> =
        accountDao.getActive().map { it.toDomain() }

    override suspend fun getAll(): List<Account> =
        accountDao.getAll().map { it.toDomain() }

    override suspend fun getById(id: String): Account? =
        accountDao.getById(id)?.toDomain()
}
