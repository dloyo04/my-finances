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

    override suspend fun replaceAll(accounts: List<Account>, entries: List<LedgerEntry>) {
        this.accounts = accounts
        this.entries = entries
        replaceAllCallCount++
    }
}
