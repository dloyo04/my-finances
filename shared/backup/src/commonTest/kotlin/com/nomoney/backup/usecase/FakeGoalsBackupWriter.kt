package com.nomoney.backup.usecase

import com.nomoney.goals.domain.GoalContribution
import com.nomoney.goals.domain.SavingsGoal
import com.nomoney.goals.repository.GoalsBackupWriter

/** In-memory fake of [GoalsBackupWriter] for backup-module unit tests. */
class FakeGoalsBackupWriter : GoalsBackupWriter {

    var goals: List<SavingsGoal> = emptyList()
        private set
    var contributions: List<GoalContribution> = emptyList()
        private set
    var replaceAllCallCount: Int = 0
        private set

    override suspend fun replaceAll(goals: List<SavingsGoal>, contributions: List<GoalContribution>) {
        this.goals = goals
        this.contributions = contributions
        replaceAllCallCount++
    }
}
