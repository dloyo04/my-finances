package com.nomoney.ledger.db

import com.nomoney.ledger.domain.DebtCommitment
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.ledger.domain.cashEntryFor
import com.nomoney.ledger.repository.DebtRecord
import com.nomoney.ledger.repository.DebtRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.ledger.repository.LinkedDebtMovement
import com.nomoney.ledger.repository.StoredDebtCommitment
import com.nomoney.money.Money
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Instant

class RoomDebtRepository(
    private val dao: LedgerWriteDao,
    private val entries: LedgerEntryRepository,
    private val clock: Clock = Clock.System,
) : DebtRepository {
    override fun observe(profileId: String?): Flow<List<DebtRecord>> = dao.observeDebts(profileId).map { rows ->
        rows.groupBy { it.commitment }.map { (owner, group) ->
            val links = group.mapNotNull { row ->
                val event = row.movement ?: return@mapNotNull null
                if (row.archivedAt != null) return@mapNotNull null
                LinkedDebtMovement(
                    event.toDomain(), requireNotNull(row.accountId),
                    Instant.fromEpochMilliseconds(requireNotNull(row.occurredAt)), event.revision,
                )
            }.sortedByDescending { it.occurredAt }
            DebtRecord(
                profileId = owner.profileId,
                commitment = owner.toDomain(),
                links = links,
                revision = owner.revision,
                archivedAt = owner.archivedAt?.let(Instant::fromEpochMilliseconds),
            )
        }
    }

    override suspend fun hasCommitments(): Boolean = dao.hasDebtCommitments()

    override suspend fun create(profileId: String, commitment: DebtCommitment) {
        require(profileId.isNotBlank())
        dao.insertDebtCommitment(commitment.toEntity(profileId))
    }

    override suspend fun editCommitment(
        profileId: String,
        commitmentId: String,
        expectedRevision: Long,
        counterpartyName: String,
        promised: Money,
    ) {
        dao.editDebtCommitment(
            profileId = profileId,
            commitmentId = commitmentId,
            expectedRevision = expectedRevision,
            counterpartyName = counterpartyName,
            promised = promised,
        )
    }

    override suspend fun archiveCommitment(
        profileId: String,
        commitmentId: String,
        expectedRevision: Long,
    ) {
        dao.archiveDebtCommitment(
            profileId = profileId,
            commitmentId = commitmentId,
            expectedRevision = expectedRevision,
            archivedAt = clock.now().toEpochMilliseconds(),
        )
    }

    override suspend fun saveMovement(
        profileId: String,
        movement: DebtMovement,
        accountId: String,
        occurredAt: Instant,
        expectedRevision: Long?,
    ) {
        val owner = requireNotNull(dao.debtCommitment(profileId, movement.commitmentId))
        require(owner.archivedAt == null) { "Commitment is archived" }
        val previous = if (expectedRevision == null) null else requireNotNull(entries.getById(movement.ledgerEntryId))
        val cash = owner.toDomain().cashEntryFor(
            movement, accountId, previous?.postings?.single()?.id ?: "debt-${movement.id}",
            occurredAt, previous?.recordedAt ?: clock.now(),
        )
        if (expectedRevision == null) {
            dao.saveDebtMovement(profileId, owner.revision, movement, cash)
        } else {
            val edited = requireNotNull(previous).copy(
                entryType = cash.entryType, postings = cash.postings, occurredAt = cash.occurredAt,
            )
            dao.editDebtMovement(profileId, owner.revision, expectedRevision, movement, edited)
        }
    }

    override suspend fun archiveMovement(
        profileId: String,
        movementId: String,
        expectedRevision: Long,
    ) {
        dao.archiveDebtMovement(
            profileId = profileId,
            movementId = movementId,
            expectedMovementRevision = expectedRevision,
            archivedAt = clock.now().toEpochMilliseconds(),
        )
    }

    override suspend fun archiveByLedgerEntryId(ledgerEntryId: String): Boolean =
        dao.archiveDebtMovementByLedgerEntryId(
            ledgerEntryId = ledgerEntryId,
            archivedAt = clock.now().toEpochMilliseconds(),
        )

    override suspend fun readAllForBackup(): Pair<List<StoredDebtCommitment>, List<DebtMovement>> {
        val commitments = dao.allDebtCommitments().map {
            StoredDebtCommitment(
                profileId = it.profileId,
                commitment = it.toDomain(),
                revision = it.revision,
                archivedAt = it.archivedAt?.let(Instant::fromEpochMilliseconds),
            )
        }
        val movements = dao.allDebtMovements().map { it.toDomain() }
        return commitments to movements
    }
}
