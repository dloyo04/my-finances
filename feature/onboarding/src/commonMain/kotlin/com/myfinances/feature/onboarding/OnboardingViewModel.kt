package com.myfinances.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.Money
import com.myfinances.onboarding.domain.FirstAccountInput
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

    /** Welcome -> Currency. Nothing to guard: the welcome step collects no input. */
    fun goToCurrency() {
        _state.update { it.copy(step = OnboardingStep.Currency) }
    }

    /**
     * Currency -> AccountIntro. Guarded so a caller other than the
     * (disabled-until-valid) button cannot advance past an unset currency.
     */
    fun goToAccountIntro() {
        if (!_state.value.currencyStepValid) return
        _state.update { it.copy(step = OnboardingStep.AccountIntro) }
    }

    /**
     * AccountIntro -> Account, the hand-off card's own "Crear cuenta" tap.
     *
     * Seeds [OnboardingForm.accountCurrency] from [OnboardingForm.baseCurrency] the
     * FIRST time this step is reached, if nothing has set it yet — a starting guess
     * for the account currency picker, not a lock. The two fields are independent
     * from here on: an account in a different currency than the net-worth base
     * currency is the ordinary multi-currency case, not an edge case to prevent.
     */
    fun goToAccount() {
        _state.update {
            it.copy(
                step = OnboardingStep.Account,
                form = if (it.form.accountCurrency == null) {
                    it.form.copy(accountCurrency = it.form.baseCurrency)
                } else {
                    it.form
                },
            )
        }
    }

    /** Account -> SourceIntro. Guarded the same way [goToAccountIntro] is. */
    fun goToSourceIntro() {
        if (!_state.value.accountStepValid) return
        _state.update { it.copy(step = OnboardingStep.SourceIntro) }
    }

    /** SourceIntro -> Source, the hand-off card's own "Crear fuente" tap. */
    fun goToSource() {
        _state.update { it.copy(step = OnboardingStep.Source) }
    }

    /**
     * One step back — the SYSTEM back button/gesture's counterpart to
     * [goToCurrency]/[goToAccountIntro]/[goToAccount]/[goToSourceIntro]/[goToSource],
     * wired from `androidApp` rather than a button on screen (there is no back
     * control in the reference design).
     *
     * A no-op outside [OnboardingUiState.canGoBack]'s five steps: [OnboardingStep.Error]
     * and [OnboardingStep.Completed] have no form to return to, so the caller's own
     * `enabled` gate should already keep this from firing there — this check is the
     * same guarantee the forward transitions give their own step, applied in reverse.
     *
     * Never clears any field: every value already typed stays exactly as it was,
     * the same way switching steps forward keeps it.
     */
    fun goBack() {
        val previous = when (_state.value.step) {
            OnboardingStep.Currency -> OnboardingStep.Welcome
            OnboardingStep.AccountIntro -> OnboardingStep.Currency
            OnboardingStep.Account -> OnboardingStep.AccountIntro
            OnboardingStep.SourceIntro -> OnboardingStep.Account
            OnboardingStep.Source -> OnboardingStep.SourceIntro
            else -> return
        }
        _state.update { it.copy(step = previous) }
    }

    /**
     * Leaves the income source blank and runs setup — [OnboardingStep.SourceIntro]'s
     * own "Saltar por ahora", reached without ever visiting the real form. Clearing
     * the field first rather than branching around it in [finishSetup]: [toSetupInput]
     * already turns a blank name into "no income source", so skipping and typing-then-
     * clearing both go through the exact same path to the domain.
     */
    fun skipSource() {
        _state.update { it.copy(form = it.form.copy(incomeSourceName = "")) }
        finishSetup()
    }

    /**
     * Runs (or re-runs) the first-run setup transaction. Reached from the Source
     * step's own submit action and from the Error step's retry — the same call
     * either way, since [SetupUseCase] is safe to re-run from wherever it
     * stopped and the Error step collects no new input to merge in.
     *
     * Guarding on [OnboardingUiState.formIsValid] rather than only disabling the
     * calling buttons: those buttons are two callers among what could be more,
     * and neither should be able to hand the domain a form Currency or Account
     * would have refused.
     */
    fun finishSetup() {
        val current = _state.value
        if (!current.formIsValid) return

        val input = current.form.toSetupInput(id = accountId, openingDate = today()) ?: return

        // `failedStep` is NOT cleared here, unlike `onFormChange`. A retry from the
        // Error step keeps `step == Error` for the whole in-flight window — only the
        // result branch below moves it — so clearing `failedStep` early would leave
        // that screen holding a null cause for a step it is still, visibly, on.
        _state.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            when (val result = runSetup(input)) {
                is SetupResult.Success ->
                    _state.update {
                        it.copy(isSubmitting = false, step = OnboardingStep.Completed, failedStep = null)
                    }
                is SetupResult.FailedAt ->
                    _state.update {
                        it.copy(isSubmitting = false, step = OnboardingStep.Error, failedStep = result.step)
                    }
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
    val netWorthCurrency = baseCurrency ?: return null
    // The account's OWN currency, independent of `netWorthCurrency` — see
    // `OnboardingForm.accountCurrency`'s own KDoc for why these are two fields,
    // not one reused twice.
    val currency = accountCurrency ?: return null
    val amount = openingBalance.toDecimalOrNull() ?: return null
    // Mirrors `OnboardingUiState.balanceProblem`/`accountStepValid`, which is why
    // this reuses `isNegativeAmount` rather than a bare `startsWith("-")`: that
    // bare check flags "-0" as negative even though the step's OWN gate accepts
    // it as zero, so a "-0" balance would pass the Account step, reach Source,
    // and make `finishSetup` silently return null — the Create/Skip buttons going
    // dead with no message on screen, the exact symptom Test Integrity 4 exists
    // to catch. One predicate for "is this negative", used everywhere the
    // question is asked.
    //
    // A REAL negative balance still must not reach the domain: `Account.init{}`
    // rejects it too, but that surfaces as FailedAt(ACCOUNT) — the channel built
    // for repository errors — so a mistyped minus sign would read as "we could
    // not create the account" instead of as a field the user can fix.
    if (isNegativeAmount(amount)) return null
    if (accountName.isBlank()) return null

    // Optional, mirroring `accountStepValid`'s own `minimumBalanceProblem == null`
    // gate: a blank field means "no minimum", not zero — those are different
    // settings (`alertEnabled` can still be off with `minimumBalance` unset).
    // A typed value that fails to parse is refused here too, the same way a bad
    // `openingBalance` is, rather than silently dropped.
    val minimumBalanceMoney = minimumBalance.trim().takeIf { it.isNotBlank() }?.let { typed ->
        val parsedMinimum = typed.toDecimalOrNull() ?: return null
        if (isNegativeAmount(parsedMinimum)) return null
        Money(BigDecimal.parseString(parsedMinimum), currency)
    }

    return SetupInput(
        account = FirstAccountInput(
            id = id,
            name = accountName.trim(),
            accountType = accountType,
            currency = currency,
            openingBalance = Money(BigDecimal.parseString(amount), currency),
            openingDate = openingDate,
            minimumBalance = minimumBalanceMoney,
            alertEnabled = alertEnabled,
            warningThresholdRatio = warningThresholdPercent / 100.0,
        ),
        baseCurrency = netWorthCurrency,
        incomeSource = incomeSourceName.trim()
            .takeIf { it.isNotBlank() }
            ?.let {
                FirstIncomeSourceInput(
                    id = FirstIncomeSourceInput.idFor(id),
                    name = it,
                    isSeparateContext = incomeSourceSeparateContext,
                    icon = incomeSourceIcon,
                    color = incomeSourceColor,
                )
            },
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
