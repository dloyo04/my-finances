package com.myfinances.onboarding.usecase

import com.myfinances.categorization.domain.CategoryTreeSeeder
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.usecase.CreateAccountUseCase
import com.myfinances.onboarding.domain.OnboardingStateRepository
import com.myfinances.onboarding.domain.SetupInput
import com.myfinances.onboarding.domain.SetupResult
import com.myfinances.sources.repository.IncomeSourceRepository
import com.myfinances.sources.usecase.CreateIncomeSourceUseCase

/**
 * Orchestrates first-run setup by composing the ledger, categorization, and sources
 * capabilities' public use cases and ports: seeds default categories, creates the first
 * account, validates and persists the base currency, optionally creates a first income
 * source, then marks setup complete.
 *
 * The constructor is wired against every collaborator this orchestration needs; steps are
 * implemented incrementally so the constructor shape stays stable as the body grows.
 */
class SetupUseCase(
    private val categoryTreeSeeder: CategoryTreeSeeder,
    private val createAccountUseCase: CreateAccountUseCase,
    private val accountRepository: AccountRepository,
    private val createIncomeSourceUseCase: CreateIncomeSourceUseCase,
    private val incomeSourceRepository: IncomeSourceRepository,
    private val onboardingStateRepository: OnboardingStateRepository,
) {
    suspend operator fun invoke(input: SetupInput): SetupResult {
        // 1. Seed default categories (idempotent — no-op if any category already exists).
        categoryTreeSeeder.seedIfEmpty()

        // 2. Create the first account, unless a re-run already created it under this id —
        // resuming an interrupted setup must not attempt to insert a duplicate account.
        if (accountRepository.getById(input.account.id) == null) {
            createAccountUseCase(
                Account(
                    id = input.account.id,
                    name = input.account.name,
                    accountType = input.account.accountType,
                    currency = input.account.currency,
                    openingBalance = input.account.openingBalance,
                    openingDate = input.account.openingDate,
                ),
            )
        }

        return SetupResult.Success
    }
}
