package com.myfinances.ledger.repository

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock

/**
 * Pins [AccountRepository.archiveIfNotLastActive]'s default implementation against the
 * contract its own KDoc states.
 *
 * Every test double that does not override the default inherits this behavior, so a
 * default that disagrees with [com.myfinances.ledger.db.RoomAccountRepository] would let
 * those doubles report outcomes production never produces.
 */
class AccountRepositoryDefaultTest {

    /**
     * Deliberately does NOT override [AccountRepository.archiveIfNotLastActive] — the
     * inherited default is the subject under test.
     */
    private class DefaultingAccountRepository(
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

        override suspend fun update(account: Account) {
            if (accounts.containsKey(account.id)) {
                accounts[account.id] = account
            }
        }

        override suspend fun getById(id: String): Account? = accounts[id]
    }

    private fun account(id: String, archived: Boolean = false) = Account(
        id = id,
        name = "Wallet",
        accountType = AccountType.CASH,
        currency = CurrencyCode("USD"),
        openingBalance = Money(BigDecimal.parseString("100.00"), CurrencyCode("USD")),
        openingDate = LocalDate(2026, 1, 1),
        archivedAt = if (archived) Clock.System.now() else null,
    )

    @Test
    fun `archives and reports true when other active accounts remain`() = runTest {
        val repository = DefaultingAccountRepository(listOf(account("acc-1"), account("acc-2")))

        assertTrue(repository.archiveIfNotLastActive("acc-1"))

        assertNotNull(repository.getById("acc-1")?.archivedAt)
        assertEquals(listOf("acc-2"), repository.getActive().first().map { it.id })
    }

    @Test
    fun `refuses to archive the last active account`() = runTest {
        val repository = DefaultingAccountRepository(listOf(account("acc-1")))

        assertFalse(repository.archiveIfNotLastActive("acc-1"))

        assertNull(repository.getById("acc-1")?.archivedAt)
    }

    /**
     * The KDoc promises false when the id "didn't exist". The check-then-act default only
     * asks whether [id] is the last *active* account — an unknown id is not, so it falls
     * through to a no-op `archive` and still reports success.
     */
    @Test
    fun `reports false for an unknown id instead of claiming it archived one`() = runTest {
        val repository = DefaultingAccountRepository(listOf(account("acc-1"), account("acc-2")))

        assertFalse(repository.archiveIfNotLastActive("missing"))

        assertEquals(2, repository.getActive().first().size, "no account may be touched")
    }

    /**
     * The KDoc promises false when the account "was already archived". The default reaches
     * `archive` again, which rewrites `archivedAt` and destroys the original archival
     * timestamp — the soft-delete record this repository exists to preserve.
     */
    @Test
    fun `reports false for an already-archived account and keeps its original timestamp`() = runTest {
        val repository = DefaultingAccountRepository(
            listOf(account("acc-1"), account("acc-2", archived = true)),
        )
        val originalArchivedAt = repository.getById("acc-2")?.archivedAt

        assertFalse(repository.archiveIfNotLastActive("acc-2"))

        assertEquals(originalArchivedAt, repository.getById("acc-2")?.archivedAt)
    }
}
