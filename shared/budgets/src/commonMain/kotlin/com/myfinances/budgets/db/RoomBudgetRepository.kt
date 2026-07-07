package com.myfinances.budgets.db

import com.myfinances.budgets.domain.Budget
import com.myfinances.budgets.repository.BudgetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/**
 * Room-backed adapter for [BudgetRepository], delegating to [BudgetDao].
 *
 * [create] does not catch constraint violations — [BudgetDao.insert] declares no
 * `onConflict` strategy, so a collision on the unique (category_id, month) index throws
 * `androidx.sqlite.SQLiteException` and propagates to the caller. This is the DB-level guard
 * against two concurrent creates for the same (categoryId, month) both succeeding.
 *
 * Test-fidelity note: `com.myfinances.budgets.domain.FakeBudgetRepository` (commonTest)
 * mimics this same collision guard but throws its own `FakeDuplicateKeyException` instead of
 * `androidx.sqlite.SQLiteException`, because the latter's constructor is
 * `@RestrictTo(LIBRARY_GROUP)` and isn't meant to be thrown by code outside androidx.sqlite.
 * Don't treat the Fake's exception type as this class's real contract.
 */
class RoomBudgetRepository(
    private val budgetDao: BudgetDao,
) : BudgetRepository {

    override suspend fun create(budget: Budget) {
        budgetDao.insert(budget.toEntity())
    }

    override suspend fun update(budget: Budget) {
        budgetDao.update(budget.toEntity())
    }

    override suspend fun delete(id: String) {
        budgetDao.delete(id)
    }

    override suspend fun getById(id: String): Budget? =
        budgetDao.getById(id)?.toDomain()

    override suspend fun getByCategoryAndMonth(categoryId: String, month: LocalDate): Budget? =
        budgetDao.getByCategoryAndMonth(categoryId, month.toString())?.toDomain()

    override fun getAll(): Flow<List<Budget>> =
        budgetDao.getAll().map { budgets -> budgets.map { it.toDomain() } }

    override fun getForMonth(month: LocalDate): Flow<List<Budget>> =
        budgetDao.getForMonth(month.toString()).map { budgets -> budgets.map { it.toDomain() } }
}
