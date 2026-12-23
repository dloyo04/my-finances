package com.nomoney.ledger.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Room data access object for [AccountEntity].
 *
 * [getAll] and [getActive] return a [Flow] so account-list screens update reactively as
 * accounts are added or archived; callers that only need a one-shot snapshot collect the
 * current value with `.first()`.
 */
@Dao
interface AccountDao {

    @Insert
    suspend fun insert(account: AccountEntity)

    @Update
    suspend fun update(account: AccountEntity)

    @Query("UPDATE accounts SET archived_at = :archivedAt WHERE id = :id")
    suspend fun archive(id: String, archivedAt: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM postings WHERE account_id = :id)")
    suspend fun hasPostings(id: String): Boolean

    @Transaction
    suspend fun updateSafely(expected: AccountEntity, proposed: AccountEntity): Boolean {
        val current = getById(expected.id) ?: return false
        if (current != expected) return false
        if (current.currencyCode != proposed.currencyCode) {
            if (current.minimumBalanceAmount != null ||
                BigDecimal.parseString(current.openingBalanceAmount).compareTo(BigDecimal.ZERO) != 0 ||
                BigDecimal.parseString(proposed.openingBalanceAmount).compareTo(BigDecimal.ZERO) != 0 ||
                hasPostings(current.id)
            ) return false
        }
        update(proposed)
        return true
    }

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getById(id: String): AccountEntity?

    @Query("SELECT * FROM accounts")
    fun getAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE archived_at IS NULL")
    fun getActive(): Flow<List<AccountEntity>>

    /**
     * Archives [id] atomically, but only if it is not the last remaining active account.
     *
     * The "would this leave zero active accounts" check and the write happen inside the
     * same SQL statement, so SQLite's per-connection write serialization closes the
     * check-then-act race that a separate read-then-write would have.
     *
     * @return the number of rows updated: 1 if archived, 0 if [id] was the last active
     * account, didn't exist, or was already archived.
     */
    @Query(
        """
        UPDATE accounts SET archived_at = :archivedAt
        WHERE id = :id AND archived_at IS NULL
          AND (SELECT COUNT(*) FROM accounts WHERE archived_at IS NULL) > 1
        """
    )
    suspend fun archiveIfNotLastActive(id: String, archivedAt: Long): Int
}
