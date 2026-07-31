package com.myfinances.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.Money
import com.myfinances.onboarding.domain.FirstAccountInput
import com.myfinances.onboarding.domain.FirstAccountType
import com.myfinances.onboarding.domain.FirstIncomeSourceInput
import com.myfinances.onboarding.domain.SetupInput
import com.myfinances.onboarding.domain.SetupResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.random.Random

/**
 * Runs the first-run setup. A function type rather than `SetupUseCase` itself:
 * the ViewModel needs "something that turns a [SetupInput] into a
 * [SetupResult]", and depending on the concrete class would drag its six
 * collaborators into every test of this screen. The orchestration behind it is
 * already covered by `:shared:onboarding`'s own tests.
 */
typealias RunSetup = suspend (SetupInput) -> SetupResult

/**
 * State holder for the first-run wizard.
 *
 * The screen observes [state] and calls [onFormChange] / [submit]; nothing
 * suspending is exposed to the UI. Parsing the typed strings into `Money` and
 * the rest happens here, at the boundary, so the domain never receives a
 * half-finished form and the user never receives an exception for typing.
 *
 * `newId` and [today] are injected rather than called inline. Both are
 * non-determinism, and a state holder that reaches for the clock or the random
 * source directly cannot be asserted against.
 */
class OnboardingViewModel(
    private val runSetup: RunSetup,
    newId: () -> String = { defaultId() },
    private val today: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
) : ViewModel() {

    /**
     * One id for this whole wizard, generated once — NOT once per attempt.
     *
     * `SetupUseCase` makes its account step re-runnable by asking whether an
     * account with this id already exists. A fresh id on every submission is
     * exactly what defeats that: the guard can never see what the previous
     * attempt created, so a retry after a partial failure writes a SECOND
     * account with the same name and balance into the user's ledger.
     */
    private val accountId: String = newId()

    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    /**
     * Editing anything clears a previous failure. A failure banner that outlives
     * the edit meant to fix it reads as "your change did nothing".
     */
    fun onFormChange(form: OnboardingForm) {
        _state.update { it.copy(form = form, failedStep = null) }
    }

    /**
     * Runs setup if the form is complete, and does nothing at all if it is not.
     *
     * Guarding here rather than only disabling the button: the button is one
     * caller, and a screen that later submits on keyboard "done" would otherwise
     * hand the domain a form the button would have refused.
     */
    fun submit() {
        val current = _state.value
        if (!current.canSubmit) return

        val input = current.form.toSetupInput(id = accountId, openingDate = today()) ?: return

        _state.update { it.copy(isSubmitting = true, failedStep = null) }
        viewModelScope.launch {
            when (val result = runSetup(input)) {
                is SetupResult.Success ->
                    _state.update { it.copy(isSubmitting = false, step = OnboardingStep.Completed) }
                is SetupResult.FailedAt ->
                    // The step stays where it was. Advancing on failure would
                    // strand the user on a "done" screen for setup that did not
                    // finish.
                    _state.update { it.copy(isSubmitting = false, failedStep = result.step) }
            }
        }
    }
}

/**
 * Builds the domain input, or null if the form does not hold one.
 *
 * A blank income-source name becomes `null`, not a source named "". The field is
 * optional in [SetupInput] precisely so the user can skip it, and a blank-named
 * source would create a real record nobody asked for.
 */
internal fun OnboardingForm.toSetupInput(id: String, openingDate: LocalDate): SetupInput? {
    val currency = baseCurrency ?: return null
    val amount = openingBalance.toDecimalOrNull() ?: return null
    // The fourth clause of `canSubmit`, mirrored for the same reason `submit()`
    // re-guards: this function is `internal` and promises null for a form that
    // does not hold a valid input. A negative balance does not — and letting it
    // through means `Account.init{}` throws, which surfaces as FailedAt(ACCOUNT),
    // the channel for repository errors rather than for a field to fix.
    if (amount.startsWith("-")) return null
    if (accountName.isBlank()) return null

    return SetupInput(
        account = FirstAccountInput(
            id = id,
            name = accountName.trim(),
            // The first account defaults to CASH: it is the only type that
            // needs no institution behind it, so it is the one every user can
            // answer for. Choosing a type is a later screen, not a first-run
            // blocker.
            accountType = FirstAccountType.CASH,
            currency = currency,
            openingBalance = Money(BigDecimal.parseString(amount), currency),
            openingDate = openingDate,
        ),
        baseCurrency = currency,
        incomeSource = incomeSourceName.trim()
            .takeIf { it.isNotBlank() }
            ?.let { FirstIncomeSourceInput(id = FirstIncomeSourceInput.idFor(id), name = it) },
    )
}

/**
 * A wizard-scoped identifier, generated once per ViewModel — never per attempt.
 * Calling this again on a retry is the defect `accountId` exists to prevent.
 *
 * Not a UUID: `kotlin.uuid` is still experimental on this Kotlin version, and a
 * first-run account id only has to be unique within one empty database.
 */
private fun defaultId(): String =
    "acc-" + Clock.System.now().toEpochMilliseconds().toString(36) +
        "-" + Random.nextInt(from = 0x10000, until = 0xFFFFF).toString(16)
