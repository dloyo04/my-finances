package com.myfinances.backup.usecase

import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.repository.LedgerBackupWriter

/** In-memory fake of [LedgerBackupWriter] for backup-module unit tests. */
class FakeLedgerBackupWriter : LedgerBackupWriter {

    var accounts: List<Account> = emptyList()
        private set
    var entries: List<LedgerEntry> = emptyList()
        private set
    var replaceAllCallCount: Int = 0
        private set

    /**
     * When positive, the next [replaceAll] call throws instead of writing and decrements
     * this counter — simulating a transient mid-restore failure so a test can prove a
     * retry with the same bundle recovers.
     */
    var failNextCalls: Int = 0

    override suspend fun replaceAll(accounts: List<Account>, entries: List<LedgerEntry>) {
        replaceAllCallCount++
        if (failNextCalls > 0) {
            failNextCalls--
            throw IllegalStateException("simulated ledger writer failure")
        }
        this.accounts = accounts
        this.entries = entries
    }
}
