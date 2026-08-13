package com.myfinances.goals.usecase

import com.myfinances.goals.domain.GoalProgress
import com.myfinances.goals.domain.GoalProjection
import com.myfinances.goals.domain.GoalAnalyticsService
import com.myfinances.goals.repository.GoalContributionRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/**
 * Wraps [CalculateGoalProgressUseCase] and [GoalAnalyticsService.project] so a ViewModel
 * never touches [GoalContributionRepository] or the pure service directly — it only ever
 * calls a use case, per the project's ViewModels-call-use-cases-only convention.
 */
class GetGoalProjectionUseCase(
    private val goalContributionRepository: GoalContributionRepository,
    private val calculateGoalProgressUseCase: CalculateGoalProgressUseCase,
    private val goalAnalyticsService: GoalAnalyticsService = GoalAnalyticsService(),
) {

    sealed class Result {
        data class Found(val progress: GoalProgress, val projection: GoalProjection) : Result()

        /** No goal exists for the given id, or its linked account no longer resolves. */
        data object NotFound : Result()
    }

    suspend operator fun invoke(goalId: String, asOf: LocalDate): Result {
        val progress = when (val progressResult = calculateGoalProgressUseCase(goalId)) {
            is CalculateGoalProgressUseCase.Result.Calculated -> progressResult.progress
            CalculateGoalProgressUseCase.Result.GoalNotFound,
            CalculateGoalProgressUseCase.Result.LinkedAccountNotFound,
            CalculateGoalProgressUseCase.Result.LinkedAccountCurrencyMismatch -> return Result.NotFound
        }

        val contributions = goalContributionRepository.getForGoal(goalId).first()
        val projection = goalAnalyticsService.project(progress.goal, progress.currentAmount, contributions, asOf)
        return Result.Found(progress, projection)
    }
}
