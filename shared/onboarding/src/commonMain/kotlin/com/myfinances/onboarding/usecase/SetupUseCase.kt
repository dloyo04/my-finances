package com.myfinances.onboarding.usecase

import com.myfinances.categorization.domain.CategoryTreeSeeder
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.usecase.CreateAccountUseCase
import com.myfinances.money.CurrencyDefinition
import com.myfinances.onboarding.domain.OnboardingStateRepository
import com.myfinances.onboarding.domain.SetupInput
import com.myfinances.onboarding.domain.SetupResult
import com.myfinances.sources.repository.IncomeSourceRepository
import com.myfinances.sources.usecase.CreateIncomeSourceUseCase

/**
 * Orchestrates first-run setup by composing the ledger, categorization, and sources
 * capabilities' public use cases and ports: seeds default categories, creates the first
 * account, validates and persists the base currency, optionally creates a first income
 * source, and finally marks first-run setup complete.
 *
 * Completion is recorded only once every prior step has succeeded, which makes the whole
 * sequence safe to re-run: an interrupted run resumes from whichever step it left off at
 * (each creation step guards against re-creating something a prior run already produced),
 * and a run that already completed simply reaffirms that state without side effects.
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
        try {
            categoryTreeSeeder.seedIfEmpty()
        } catch (t: Throwable) {
            return SetupResult.FailedAt(SetupResult.Step.CATEGORY_SEED, t)
        }

        // 2. Create the first account, unless a re-run already created it under this id —
        // resuming an interrupted setup must not attempt to insert a duplicate account.
        try {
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
        } catch (t: Throwable) {
            return SetupResult.FailedAt(SetupResult.Step.ACCOUNT, t)
        }

        // 3. Validate the chosen base currency against the supported catalog, then persist
        // it, overwriting any previously persisted value so a re-run always reflects the
        // latest choice.
        if (!CurrencyDefinition.isValid(input.baseCurrency.value)) {
            return SetupResult.FailedAt(SetupResult.Step.BASE_CURRENCY)
        }
        try {
            onboardingStateRepository.persistBaseCurrency(input.baseCurrency)
        } catch (t: Throwable) {
            return SetupResult.FailedAt(SetupResult.Step.BASE_CURRENCY, t)
        }

        // 4. Create the optional first income source, unless a re-run already created it
        // under this id — resuming an interrupted setup must not attempt to insert a
        // duplicate income source, which would otherwise crash on a primary-key conflict.
        try {
            input.incomeSource?.let { source ->
                if (incomeSourceRepository.getById(source.id) == null) {
                    createIncomeSourceUseCase(source.id, source.name)
                }
            }
        } catch (t: Throwable) {
            return SetupResult.FailedAt(SetupResult.Step.INCOME_SOURCE, t)
        }

        // 5. Mark first-run setup complete. This MUST be the last step, unconditional on
        // reaching this point: every prior step has already succeeded (any earlier failure
        // returns before this line), so a re-run interrupted before completion always leaves
        // the flag unset and safely resumable, while a re-run after completion simply
        // reaffirms it.
        onboardingStateRepository.markSetupComplete()

        return SetupResult.Success
    }
}
