package com.nomoney.ledger.repository

import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.ledger.domain.LedgerEntry

/**
 * Port (interface) for restoring this module's data from a backup.
 *
 * Restore is always a full replace (never a merge): [replaceAll] wipes every existing
 * account and ledger entry — together with their postings and category allocations —
 * before inserting the given ones, all as a single atomic write. The given [accounts] and
 * [entries] must carry the exact ids recorded in the backup; [replaceAll] never
 * regenerates or remaps an id.
 *
 * [replaceAll] is a deliberate, narrow exception to the project's soft-delete convention:
 * it hard-deletes existing accounts and entries rather than archiving them. This is safe
 * ONLY here because a restore is a single atomic transaction that replaces the entire
 * local ledger with the backup's content — there is no partial state to resolve history
 * against, since the backup itself becomes the complete data set. This port must never be
 * used for ordinary user-facing deletion, which stays soft-delete everywhere else.
 */
interface LedgerBackupWriter {

    /**
     * Wipes all existing accounts and ledger entries (postings and category allocations
     * are reaped along with their owning entry) and inserts [accounts] and [entries] in
     * their place, atomically. Ids are preserved exactly as given.
     */
    suspend fun replaceAll(
        accounts: List<Account>,
        entries: List<LedgerEntry>,
        debtCommitments: List<StoredDebtCommitment> = emptyList(),
        debtMovements: List<DebtMovement> = emptyList(),
    )
}
