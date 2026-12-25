package com.nomoney.ledger.repository

import com.nomoney.ledger.domain.DebtCommitment
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.money.Money
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/** Active links and their cash entries come from the same ledger snapshot. */
data class LinkedDebtMovement(
    val movement: DebtMovement,
    val accountId: String,
    val occurredAt: Instant,
    val revision: Long,
)

data class DebtRecord(
    val profileId: String,
    val commitment: DebtCommitment,
    val links: List<LinkedDebtMovement>,
    val revision: Long = 0L,
    val archivedAt: Instant? = null,
)

data class StoredDebtCommitment(
    val profileId: String,
    val commitment: DebtCommitment,
    val revision: Long = 0L,
    val archivedAt: Instant? = null,
)

/** A null profile is an aggregate read only. Every write requires a concrete owner. */
interface DebtRepository {
    fun observe(profileId: String?): Flow<List<DebtRecord>>
    suspend fun hasCommitments(): Boolean
    suspend fun create(profileId: String, commitment: DebtCommitment)

    /** Updates a commitment's counterparty name and agreed principal while preserving currency, direction, and linked movements. */
    suspend fun editCommitment(
        profileId: String,
        commitmentId: String,
        expectedRevision: Long,
        counterpartyName: String,
        promised: Money,
    ): Unit = throw UnsupportedOperationException("editCommitment is not implemented")

    /** Soft-deletes a commitment from the active list while keeping its historical linked cash movements intact. */
    suspend fun archiveCommitment(
        profileId: String,
        commitmentId: String,
        expectedRevision: Long,
    ): Unit = throw UnsupportedOperationException("archiveCommitment is not implemented")

    /** A null revision creates a link; an edit must match the version the user reviewed. */
    suspend fun saveMovement(
        profileId: String,
        movement: DebtMovement,
        accountId: String,
        occurredAt: Instant,
        expectedRevision: Long? = null,
    )

    /** Soft-deletes a linked debt movement and bumps its revision atomically. */
    suspend fun archiveMovement(
        profileId: String,
        movementId: String,
        expectedRevision: Long,
    ): Unit = throw UnsupportedOperationException("archiveMovement is not implemented")

    /**
     * Archives a linked debt movement given its [ledgerEntryId] in a single transaction.
     * Returns `false` when [ledgerEntryId] is an ordinary unlinked ledger entry.
     */
    suspend fun archiveByLedgerEntryId(ledgerEntryId: String): Boolean = false

    /** Returns every stored commitment and movement across all profiles (including archived entries) for backup export. */
    suspend fun readAllForBackup(): Pair<List<StoredDebtCommitment>, List<DebtMovement>> =
        emptyList<StoredDebtCommitment>() to emptyList()
}
