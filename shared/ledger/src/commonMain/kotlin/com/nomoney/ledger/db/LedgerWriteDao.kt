package com.nomoney.ledger.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.ledger.domain.DebtCommitment
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.ledger.domain.DebtMovementKind
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.money.Money
import com.nomoney.ledger.domain.cashEntryFor
import kotlinx.coroutines.flow.Flow
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Room data access object providing atomic cross-table writes for a [LedgerEntryEntity]
 * together with its [PostingEntity] and [CategoryAllocationEntity] rows.
 *
 * A ledger entry, its postings, and its category allocations must always be persisted as
 * a single unit: for a transfer (two postings) either the entry and both postings are
 * written, or none of them are; for a split entry, either the entry and every allocation
 * land, or none do. Both [saveEntryWithPostings] and [updateEntryWithPostings] are wrapped
 * in a single `@Transaction`, so a failure on any one insert rolls back the whole write.
 *
 * [updateEntryWithPostings] replaces the full posting and allocation sets: it clears every
 * existing row for the entry before inserting the new ones, so editing an entry (which can
 * change amounts, accounts, split allocations, or the number of postings) never collides
 * with the previous rows on their primary key.
 *
 * This is a deliberate exception to the project's general soft-delete convention, which
 * applies to entities *referenced by* a [LedgerEntry]/[PostingEntity] (accounts,
 * categories, income sources) so that history stays resolvable after they are archived.
 * A [PostingEntity] or [CategoryAllocationEntity] itself carries no independent identity
 * or `archivedAt` column — each is a value row owned by its parent entry, and
 * [updateEntryRow] already overwrites that parent entry's own fields in place. Replacing
 * its postings/allocations on edit is consistent with that same "current state of this
 * entry" semantics, not a departure from it. Superseded amounts are not required to remain
 * queryable; reconciliation history is tracked instead through dedicated adjustment
 * entries (see `ReconciliationService`).
 */
@Dao
abstract class LedgerWriteDao {

    @Insert
    abstract suspend fun insertDebtCommitment(commitment: DebtCommitmentEntity)

    @Insert
    abstract suspend fun insertDebtMovement(movement: DebtMovementEntity)

    @Query("SELECT * FROM debt_commitments WHERE profile_id = :profileId AND id = :id")
    abstract suspend fun debtCommitment(profileId: String, id: String): DebtCommitmentEntity?

    @Query("SELECT * FROM debt_commitments WHERE id = :id")
    abstract suspend fun debtCommitmentById(id: String): DebtCommitmentEntity?

    @Query("SELECT * FROM debt_commitments ORDER BY id")
    abstract suspend fun allDebtCommitments(): List<DebtCommitmentEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM debt_commitments)")
    abstract suspend fun hasDebtCommitments(): Boolean

    @Query("SELECT * FROM debt_movements WHERE id = :id")
    abstract suspend fun debtMovement(id: String): DebtMovementEntity?

    @Query("SELECT * FROM debt_movements WHERE ledger_entry_id = :ledgerEntryId")
    abstract suspend fun debtMovementByLedgerEntry(ledgerEntryId: String): DebtMovementEntity?

    @Query("SELECT * FROM debt_movements ORDER BY id")
    abstract suspend fun allDebtMovements(): List<DebtMovementEntity>

    @Query("SELECT * FROM ledger_entries WHERE id = :id")
    abstract suspend fun debtLedgerEntry(id: String): LedgerEntryEntity?

    @Query("SELECT * FROM accounts WHERE id = :id")
    abstract suspend fun debtAccount(id: String): AccountEntity?

    @Update
    abstract suspend fun updateDebtCommitmentRow(commitment: DebtCommitmentEntity): Int

    @Query("SELECT * FROM debt_movements WHERE commitment_id = :commitmentId ORDER BY id")
    abstract suspend fun debtMovementsForCommitment(commitmentId: String): List<DebtMovementEntity>

    @Update
    abstract suspend fun updateDebtMovementRow(movement: DebtMovementEntity): Int

    @Query("""
        SELECT c.id AS c_id, c.profile_id AS c_profile_id, c.direction AS c_direction,
            c.counterparty_name AS c_counterparty_name, c.promised_amount AS c_promised_amount,
            c.currency_code AS c_currency_code, c.revision AS c_revision, c.archived_at AS c_archived_at,
            m.id AS m_id, m.commitment_id AS m_commitment_id, m.ledger_entry_id AS m_ledger_entry_id,
            m.kind AS m_kind, m.actual_amount AS m_actual_amount, m.actual_currency AS m_actual_currency,
            m.commitment_amount AS m_commitment_amount, m.commitment_currency AS m_commitment_currency,
            m.rate_base_currency AS m_rate_base_currency, m.rate_quote_currency AS m_rate_quote_currency,
            m.confirmed_rate AS m_confirmed_rate, m.revision AS m_revision,
            p.account_id AS accountId, e.occurred_at AS occurredAt, e.archived_at AS archivedAt
        FROM debt_commitments c
        LEFT JOIN debt_movements m ON m.commitment_id = c.id
        LEFT JOIN ledger_entries e ON e.id = m.ledger_entry_id
        LEFT JOIN postings p ON p.ledger_entry_id = e.id
        WHERE (:profileId IS NULL OR c.profile_id = :profileId)
        ORDER BY c.id, m.id
    """)
    abstract fun observeDebts(profileId: String?): Flow<List<DebtRow>>

    @Query("SELECT EXISTS(SELECT 1 FROM debt_movements WHERE ledger_entry_id = :id)")
    abstract suspend fun isDebtEntry(id: String): Boolean

    @Insert
    abstract suspend fun insertEntry(entry: LedgerEntryEntity)

    @Update
    abstract suspend fun updateEntryRow(entry: LedgerEntryEntity)

    @Insert
    abstract suspend fun insertPostings(postings: List<PostingEntity>)

    @Query("DELETE FROM postings WHERE ledger_entry_id = :ledgerEntryId")
    abstract suspend fun deletePostingsForEntry(ledgerEntryId: String)

    @Insert
    abstract suspend fun insertCategoryAllocations(allocations: List<CategoryAllocationEntity>)

    @Query("DELETE FROM category_allocation WHERE ledger_entry_id = :ledgerEntryId")
    abstract suspend fun deleteCategoryAllocationsForEntry(ledgerEntryId: String)

    @Query("UPDATE ledger_entries SET archived_at = :archivedAt WHERE id = :id")
    abstract suspend fun archiveEntryRow(id: String, archivedAt: Long): Int

    @Transaction
    open suspend fun archiveOrdinaryEntry(id: String, archivedAt: Long) {
        require(!isDebtEntry(id)) { "Linked debt entries must be archived through the debt writer" }
        archiveEntryRow(id, archivedAt)
    }

    @Transaction
    open suspend fun editDebtCommitment(
        profileId: String,
        commitmentId: String,
        expectedRevision: Long,
        counterpartyName: String,
        promised: Money,
    ) {
        val stored = requireNotNull(debtCommitment(profileId, commitmentId)) { "Commitment does not belong to profile" }
        require(stored.archivedAt == null) { "Commitment is archived" }
        require(stored.revision == expectedRevision && stored.revision < Long.MAX_VALUE) { "Stale or exhausted commitment revision" }
        val cleanName = counterpartyName.trim()
        require(cleanName.isNotEmpty()) { "Counterparty name must not be blank" }
        require(promised.currency.value == stored.currencyCode) { "Commitment currency cannot change" }
        require(promised.amount > BigDecimal.ZERO) { "Promised amount must be positive" }
        val delivered = debtMovementsForCommitment(commitmentId)
            .filter { movementRow -> debtLedgerEntry(movementRow.ledgerEntryId)?.archivedAt == null }
            .map { it.toDomain() }
            .filter { it.kind == DebtMovementKind.DELIVERY }
            .fold(BigDecimal.ZERO) { acc, item -> acc + item.commitmentAmount.amount }
        require(promised.amount >= delivered) { "Promised amount cannot be less than delivered amount" }
        val updated = DebtCommitment(
            id = stored.id,
            direction = DebtDirection.valueOf(stored.direction),
            counterpartyName = cleanName,
            promised = promised,
        )
        require(updateDebtCommitmentRow(updated.toEntity(profileId, stored.revision + 1, null)) == 1) { "Commitment update failed" }
    }

    @Transaction
    open suspend fun archiveDebtCommitment(
        profileId: String,
        commitmentId: String,
        expectedRevision: Long,
        archivedAt: Long,
    ) {
        val stored = requireNotNull(debtCommitment(profileId, commitmentId)) { "Commitment does not belong to profile" }
        require(stored.archivedAt == null) { "Commitment is already archived" }
        require(stored.revision == expectedRevision && stored.revision < Long.MAX_VALUE) { "Stale or exhausted commitment revision" }
        require(updateDebtCommitmentRow(stored.copy(revision = stored.revision + 1, archivedAt = archivedAt)) == 1) { "Commitment archive failed" }
    }

    private suspend fun validateDebtEntry(profileId: String, expectedRevision: Long, movement: DebtMovement, entry: LedgerEntry) {
        val stored = requireNotNull(debtCommitment(profileId, movement.commitmentId)) { "Commitment does not belong to profile" }
        require(stored.archivedAt == null) { "Commitment is archived" }
        require(stored.revision == expectedRevision) { "Stale commitment revision" }
        require(entry.id == movement.ledgerEntryId && entry.archivedAt == null) { "Invalid linked entry" }
        val posting = entry.postings.singleOrNull() ?: throw IllegalArgumentException("Debt entry must have one posting")
        require(posting.ledgerEntryId == entry.id) { "Posting must belong to entry" }
        val account = requireNotNull(debtAccount(posting.accountId)) { "Account does not exist" }
        require(account.profileId == profileId && account.archivedAt == null) { "Account must be active and belong to profile" }
        require(account.currencyCode == posting.currency.value) { "Posting currency does not match account" }
        val expected = stored.toDomain().cashEntryFor(movement, posting.accountId, posting.id, entry.occurredAt, entry.recordedAt)
        val expectedPosting = expected.postings.single()
        require(entry.entryType == expected.entryType && posting.currency == expectedPosting.currency &&
            posting.amount.compareTo(expectedPosting.amount) == 0) { "Posting must match the confirmed debt movement" }
    }

    @Transaction
    open suspend fun saveDebtMovement(profileId: String, expectedCommitmentRevision: Long, movement: DebtMovement, entry: LedgerEntry) {
        validateDebtEntry(profileId, expectedCommitmentRevision, movement, entry)
        require(debtMovement(movement.id) == null && debtLedgerEntry(entry.id) == null) { "Movement or entry already exists" }
        saveEntryWithPostings(entry.toEntity(), entry.postings.map { it.toEntity() },
            entry.categoryAllocations.map { allocation -> allocation.toEntity(debtAllocationId(), entry.id) })
        insertDebtMovement(movement.toEntity())
    }

    @Transaction
    open suspend fun editDebtMovement(profileId: String, expectedCommitmentRevision: Long, expectedMovementRevision: Long, movement: DebtMovement, entry: LedgerEntry) {
        validateDebtEntry(profileId, expectedCommitmentRevision, movement, entry)
        val existing = requireNotNull(debtMovement(movement.id)) { "Movement does not exist" }
        require(existing.revision == expectedMovementRevision && existing.commitmentId == movement.commitmentId &&
            existing.ledgerEntryId == movement.ledgerEntryId) { "Stale movement or changed linkage" }
        val oldEntry = requireNotNull(debtLedgerEntry(entry.id)) { "Linked entry does not exist" }
        require(oldEntry.archivedAt == null && oldEntry.recordedAt == entry.recordedAt.toEpochMilliseconds()) { "Archived entry or changed recording time" }
        require(existing.revision < Long.MAX_VALUE) { "Movement revision exhausted" }
        require(updateDebtMovementRow(movement.toEntity(existing.revision + 1)) == 1) { "Movement update failed" }
        replaceEntryWithPostings(entry.toEntity(), entry.postings.map { it.toEntity() },
            entry.categoryAllocations.map { allocation -> allocation.toEntity(debtAllocationId(), entry.id) })
    }

    @Transaction
    open suspend fun archiveDebtMovement(profileId: String, movementId: String, expectedMovementRevision: Long, archivedAt: Long) {
        val movement = requireNotNull(debtMovement(movementId)) { "Movement does not exist" }
        requireNotNull(debtCommitment(profileId, movement.commitmentId)) { "Commitment does not belong to profile" }
        require(movement.revision == expectedMovementRevision && movement.revision < Long.MAX_VALUE) { "Stale or exhausted movement revision" }
        val entry = requireNotNull(debtLedgerEntry(movement.ledgerEntryId)) { "Linked entry does not exist" }
        require(entry.archivedAt == null) { "Linked entry is archived" }
        require(updateDebtMovementRow(movement.copy(revision = movement.revision + 1)) == 1) { "Movement update failed" }
        check(archiveEntryRow(entry.id, archivedAt) == 1) { "Entry archive failed" }
    }

    @Transaction
    open suspend fun archiveDebtMovementByLedgerEntryId(ledgerEntryId: String, archivedAt: Long): Boolean {
        val movement = debtMovementByLedgerEntry(ledgerEntryId) ?: return false
        val commitment = requireNotNull(debtCommitmentById(movement.commitmentId)) { "Commitment does not exist" }
        archiveDebtMovement(commitment.profileId, movement.id, movement.revision, archivedAt)
        return true
    }

    @Query("SELECT currency_code FROM accounts WHERE id = :accountId")
    abstract suspend fun accountCurrency(accountId: String): String?

    private suspend fun validatePostingCurrencies(postings: List<PostingEntity>) {
        for (posting in postings) {
            val currency = accountCurrency(posting.accountId)
            require(currency == null || currency == posting.currencyCode) {
                "Posting currency does not match account currency"
            }
        }
    }

    @Transaction
    open suspend fun saveEntryWithPostings(
        entry: LedgerEntryEntity,
        postings: List<PostingEntity>,
        categoryAllocations: List<CategoryAllocationEntity> = emptyList(),
    ) {
        validatePostingCurrencies(postings)
        insertEntry(entry)
        insertPostings(postings)
        if (categoryAllocations.isNotEmpty()) {
            insertCategoryAllocations(categoryAllocations)
        }
    }

    @Transaction
    open suspend fun updateEntryWithPostings(
        entry: LedgerEntryEntity,
        postings: List<PostingEntity>,
        categoryAllocations: List<CategoryAllocationEntity> = emptyList(),
    ) {
        require(!isDebtEntry(entry.id)) { "Linked debt entries must be edited through the debt writer" }
        replaceEntryWithPostings(entry, postings, categoryAllocations)
    }

    private suspend fun replaceEntryWithPostings(
        entry: LedgerEntryEntity,
        postings: List<PostingEntity>,
        categoryAllocations: List<CategoryAllocationEntity>,
    ) {
        validatePostingCurrencies(postings)
        updateEntryRow(entry)
        deletePostingsForEntry(entry.id)
        insertPostings(postings)
        deleteCategoryAllocationsForEntry(entry.id)
        if (categoryAllocations.isNotEmpty()) {
            insertCategoryAllocations(categoryAllocations)
        }
    }

    @Query("DELETE FROM debt_movements")
    abstract suspend fun deleteAllDebtMovements()

    @Query("DELETE FROM debt_commitments")
    abstract suspend fun deleteAllDebtCommitments()

    @Query("DELETE FROM accounts")
    abstract suspend fun deleteAllAccounts()

    @Query("DELETE FROM ledger_entries")
    abstract suspend fun deleteAllEntries()

    @Insert
    abstract suspend fun insertAccounts(accounts: List<AccountEntity>)

    @Insert
    abstract suspend fun insertEntries(entries: List<LedgerEntryEntity>)

    @Insert
    abstract suspend fun insertDebtCommitments(commitments: List<DebtCommitmentEntity>)

    @Insert
    abstract suspend fun insertDebtMovements(movements: List<DebtMovementEntity>)

    /**
     * Restore-only, full-replace write: wipes every existing debt movement, debt commitment,
     * account, and ledger entry (deleting `ledger_entries` cascades its `postings` and
     * `category_allocation` rows via their FK `ON DELETE CASCADE`) and inserts [accounts],
     * [entries], [postings], [categoryAllocations], [debtCommitments], and [debtMovements]
     * in their place, atomically. Ids are inserted verbatim.
     */
    @Transaction
    open suspend fun replaceAll(
        accounts: List<AccountEntity>,
        entries: List<LedgerEntryEntity>,
        postings: List<PostingEntity>,
        categoryAllocations: List<CategoryAllocationEntity>,
        debtCommitments: List<DebtCommitmentEntity> = emptyList(),
        debtMovements: List<DebtMovementEntity> = emptyList(),
    ) {
        deleteAllDebtMovements()
        deleteAllDebtCommitments()
        deleteAllEntries()
        deleteAllAccounts()
        insertAccounts(accounts)
        insertEntries(entries)
        if (postings.isNotEmpty()) {
            insertPostings(postings)
        }
        if (categoryAllocations.isNotEmpty()) {
            insertCategoryAllocations(categoryAllocations)
        }
        if (debtCommitments.isNotEmpty()) {
            insertDebtCommitments(debtCommitments)
        }
        if (debtMovements.isNotEmpty()) {
            insertDebtMovements(debtMovements)
        }
    }
}

@OptIn(ExperimentalUuidApi::class)
private fun debtAllocationId(): String = Uuid.random().toString()
