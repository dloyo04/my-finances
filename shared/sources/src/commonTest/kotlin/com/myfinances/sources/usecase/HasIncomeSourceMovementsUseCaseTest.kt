package com.myfinances.sources.usecase

import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.repository.LedgerEntryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Counts how many times [LedgerEntryRepository.hasActiveEntriesForIncomeSource] is
 * called, so the use case's own contract — a thin pass-through with no caching and
 * no re-query logic of its own — is falsifiable. The "once per form open" discipline
 * belongs to the ViewModel that calls this use case, not to the use case itself.
 */
private class CountingLedgerEntryRepository(
    private val result: Boolean,
) : LedgerEntryRepository {
    var invocationCount = 0
        private set

    override suspend fun saveEntry(entry: LedgerEntry) = error("not used by this test")
    override suspend fun update(entry: LedgerEntry) = error("not used by this test")
    override suspend fun softDelete(id: String) = error("not used by this test")
    override suspend fun getById(id: String): LedgerEntry? = error("not used by this test")
    override fun getByAccount(accountId: String): Flow<List<LedgerEntry>> = error("not used by this test")
    override fun getAll(): Flow<List<LedgerEntry>> = error("not used by this test")

    override suspend fun hasActiveEntriesForIncomeSource(incomeSourceId: String): Boolean {
        invocationCount++
        return result
    }
}

class HasIncomeSourceMovementsUseCaseTest {

    @Test
    fun `reports the port's true result unchanged`() = runTest {
        val repository = CountingLedgerEntryRepository(result = true)
        val useCase = HasIncomeSourceMovementsUseCase(repository)

        assertTrue(useCase("source-1"))
    }

    @Test
    fun `reports the port's false result unchanged`() = runTest {
        val repository = CountingLedgerEntryRepository(result = false)
        val useCase = HasIncomeSourceMovementsUseCase(repository)

        assertFalse(useCase("source-1"))
    }

    /**
     * Two calls with the same id must reach the port twice: a memoizing use case
     * answers the second from memory and stops at one, and a double-querying one
     * overshoots to four.
     */
    @Test
    fun `queries the port on every invocation instead of caching`() = runTest {
        val repository = CountingLedgerEntryRepository(result = true)
        val useCase = HasIncomeSourceMovementsUseCase(repository)

        useCase("source-1")
        useCase("source-1")

        assertEquals(2, repository.invocationCount)
    }
}
