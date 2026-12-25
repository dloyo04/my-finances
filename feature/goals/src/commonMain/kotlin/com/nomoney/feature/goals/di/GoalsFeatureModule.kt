package com.nomoney.feature.goals.di

import com.nomoney.feature.goals.GoalsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val goalsFeatureModule = module {
    viewModel {
        GoalsViewModel(
            getGoals = get(),
            getGoalProjection = get(),
            goalContributionRepository = get(),
            createSavingsGoal = get(),
            editSavingsGoal = get(),
            archiveSavingsGoal = get(),
            recordGoalContribution = get(),
            accountRepository = get(),
            baseCurrencyConfig = get(),
        )
    }
}
