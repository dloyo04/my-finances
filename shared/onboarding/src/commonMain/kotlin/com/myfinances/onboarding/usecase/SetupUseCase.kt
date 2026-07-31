package com.myfinances.onboarding.usecase

import com.myfinances.categorization.domain.CategoryTreeSeeder
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.usecase.CreateAccountUseCase
import com.myfinances.money.CurrencyDefinition
import com.myfinances.onboarding.domain.FirstIncomeSourceInput
import com.myfinances.onboarding.domain.toLedgerType
import com.myfinances.onboarding.domain.OnboardingStateRepository
import com.myfinances.onboarding.domain.SetupInput
import com.myfinances.onboarding.domain.SetupResult
import com.myfinances.sources.repository.IncomeSourceRepository
import com.myfinances.sources.usecase.CreateIncomeSourceUseCase
import kotlinx.coroutines.CancellationException

/**
 * Orchestrates first-run setup by composing the ledger, categorization, and sources
 * capabilities' public use cases and ports: seeds default categories, creates the first
 * account, validates and persists the base currency, optionally creates a first income
 * source, and finally marks first-run setup complete.
 *
 * Completion is recorded only once every prior step has succeeded, so an interrupted run
 * leaves the flag unset and is safe to re-run, and a run that already completed simply
 * reaffirms that state.
 *
 * RE-RUN SAFETY IS A CONTRACT WITH THE CALLER, not a property of this class alone. The
 * account and income-source steps recognise their own prior output by id, so they can only
 * resume if the caller passes THE SAME [SetupInput.account] id on every attempt. A caller
 * that mints a fresh id per attempt gets a second account instead of a resumed one — the
 * KDoc here used to claim the guards were sufficient on their own, and the one real caller
 * was doing exactly that.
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
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (t: Throwable) {
            return SetupResult.FailedAt(SetupResult.Step.CATEGORY_SEED, t)
        }

        // 2. Create the first account, or UPDATE the one a previous attempt already
        // created under this id. Skipping instead of updating would make a retry
        // discard whatever the user corrected before retrying — they would fix a
        // typo in the account name, submit, and land on "all done" over the old
        // name with no indication their edit went nowhere.
        //
        // This step is only re-runnable at all because the caller keeps ONE id for
        // the whole wizard. A caller that minted a fresh id per attempt would land
        // in the `null` branch every time and insert a second account.
        try {
            // Translated HERE, at the one place onboarding meets the ledger.
            val accountType = input.account.accountType.toLedgerType()
            val existing = accountRepository.getById(input.account.id)
            // `Account`'s own default applies whenever the form left the ratio
            // unset — `FirstAccountInput` never restates that number, so the two
            // cannot drift out of sync the way two separately-typed defaults could.
            val warningThresholdRatio = input.account.warningThresholdRatio
                ?: Account.DEFAULT_WARNING_THRESHOLD_RATIO
            if (existing == null) {
                createAccountUseCase(
                    Account(
                        id = input.account.id,
                        name = input.account.name,
                        accountType = accountType,
                        currency = input.account.currency,
                        openingBalance = input.account.openingBalance,
                        openingDate = input.account.openingDate,
                        minimumBalance = input.account.minimumBalance,
                        alertEnabled = input.account.alertEnabled,
                        warningThresholdRatio = warningThresholdRatio,
                    ),
                )
            } else {
                // COPIED, never rebuilt. `Account` carries three fields that
                // `FirstAccountInput` still knows nothing about — `archivedAt` and the
                // two bank-link ids. Constructing a fresh one here would reset those on
                // every re-run, and resetting `archivedAt` would UN-ARCHIVE a
                // soft-deleted account, which Golden Rule 6 exists to prevent. Same
                // shape the income-source arm below already uses.
                accountRepository.update(
                    existing.copy(
                        name = input.account.name,
                        accountType = accountType,
                        currency = input.account.currency,
                        openingBalance = input.account.openingBalance,
                        openingDate = input.account.openingDate,
                        minimumBalance = input.account.minimumBalance,
                        alertEnabled = input.account.alertEnabled,
                        warningThresholdRatio = warningThresholdRatio,
                    ),
                )
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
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
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (t: Throwable) {
            return SetupResult.FailedAt(SetupResult.Step.BASE_CURRENCY, t)
        }

        // 4. Create the optional first income source, or rename the one a previous
        // attempt created. Same reasoning as the account step above: skipping would
        // insert nothing and silently keep the old name.
        try {
            val source = input.incomeSource
            if (source == null) {
                // The user cleared the field before retrying. Leaving the earlier one
                // in place would show "all done" over an income source they just
                // deleted. With no input there is no id to look up, so the one a
                // first-run attempt would have used is derived — the single place
                // that rule is written, shared with the caller that builds it.
                // Archived rather than removed: entries can reference a source.
                incomeSourceRepository
                    .getById(FirstIncomeSourceInput.idFor(input.account.id))
                    ?.let { incomeSourceRepository.archive(it.id) }
            } else {
                val existing = incomeSourceRepository.getById(source.id)
                when {
                    existing == null -> createIncomeSourceUseCase(
                        id = source.id,
                        name = source.name,
                        isSeparateContext = source.isSeparateContext,
                        icon = source.icon,
                        color = source.color,
                    )
                    // `archivedAt` is checked as well as the name/icon/color/context,
                    // because a user can clear the field, retry, and then change their
                    // mind. `getById` returns archived rows, and `copy(name = ...)`
                    // preserves `archivedAt` — so comparing the name alone would find
                    // the row, see nothing to change, and leave them on "all done" over
                    // an income source that stays invisible OR shows the wrong icon.
                    // Re-adding one has to un-archive it.
                    existing.archivedAt != null ||
                        existing.name != source.name ||
                        existing.isSeparateContext != source.isSeparateContext ||
                        existing.icon != source.icon ||
                        existing.color != source.color ->
                        incomeSourceRepository.update(
                            existing.copy(
                                name = source.name,
                                isSeparateContext = source.isSeparateContext,
                                icon = source.icon,
                                color = source.color,
                                archivedAt = null,
                            ),
                        )
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (t: Throwable) {
            return SetupResult.FailedAt(SetupResult.Step.INCOME_SOURCE, t)
        }

        // 5. Mark first-run setup complete. This MUST be the last step, unconditional on
        // reaching this point: every prior step has already succeeded (any earlier failure
        // returns before this line), so a re-run interrupted before completion always leaves
        // the flag unset and safely resumable, while a re-run after completion simply
        // reaffirms it.
        try {
            onboardingStateRepository.markSetupComplete()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (t: Throwable) {
            return SetupResult.FailedAt(SetupResult.Step.COMPLETION, t)
        }

        return SetupResult.Success
    }
}
