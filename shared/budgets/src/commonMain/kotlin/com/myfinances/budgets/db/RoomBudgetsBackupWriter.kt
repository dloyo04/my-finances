package com.myfinances.budgets.db

import com.myfinances.budgets.domain.Budget
import com.myfinances.budgets.repository.BudgetsBackupWriter

/**
 * Room-backed adapter for [BudgetsBackupWriter].
 *
 * [replaceAll] delegates to [BudgetWriteDao.replaceAll], which wipes every existing
 * budget and inserts the given ones in a single `@Transaction`.
 */
class RoomBudgetsBackupWriter(
    private val budgetWriteDao: BudgetWriteDao,
) : BudgetsBackupWriter {

    override suspend fun replaceAll(budgets: List<Budget>) {
        budgetWriteDao.replaceAll(budgets.map { it.toEntity() })
    }
}
