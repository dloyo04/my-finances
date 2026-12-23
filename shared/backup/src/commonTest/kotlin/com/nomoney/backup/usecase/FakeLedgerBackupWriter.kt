package com.nomoney.backup.usecase

import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.repository.LedgerBackupWriter
import com.nomoney.ledger.repository.StoredDebtCommitment

/** In-memory fake of [LedgerBackupWriter] for backup-module unit tests. */
class FakeLedgerBackupWriter : LedgerBackupWriter {

    var accounts: List<Account> = emptyList()
        private set
    var entries: List<LedgerEntry> = emptyList()
        private set
    var debtCommitments: List<StoredDebtCommitment> = emptyList()
        private set
    var debtMovements: List<DebtMovement> = emptyList()
        private set
    var replaceAllCallCount: Int = 0
        private set

    /**
     * When positive, the next [replaceAll] call throws instead of writing and decrements
     * this counter — simulating a transient mid-restore failure so a test can prove a
     * retry with the same bundle recovers.
     */
    var failNextCalls: Int = 0

    override suspend fun replaceAll(
        accounts: List<Account>,
        entries: List<LedgerEntry>,
        debtCommitments: List<StoredDebtCommitment>,
        debtMovements: List<DebtMovement>,
    ) {
        replaceAllCallCount++
        if (failNextCalls > 0) {
            failNextCalls--
            throw IllegalStateException("simulated ledger writer failure")
        }
        this.accounts = accounts
        this.entries = entries
        this.debtCommitments = debtCommitments
        this.debtMovements = debtMovements
    }
}
