package com.myfinances.backup.usecase

import com.myfinances.budgets.domain.Budget
import com.myfinances.budgets.repository.BudgetsBackupWriter

/** In-memory fake of [BudgetsBackupWriter] for backup-module unit tests. */
class FakeBudgetsBackupWriter : BudgetsBackupWriter {

    var budgets: List<Budget> = emptyList()
        private set
    var replaceAllCallCount: Int = 0
        private set

    override suspend fun replaceAll(budgets: List<Budget>) {
        this.budgets = budgets
        replaceAllCallCount++
    }
}
