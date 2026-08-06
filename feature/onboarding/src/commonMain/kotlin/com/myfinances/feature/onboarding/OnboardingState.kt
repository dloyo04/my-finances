package com.myfinances.feature.onboarding

import androidx.compose.runtime.Immutable
import com.myfinances.money.CurrencyCode
import com.myfinances.onboarding.domain.FirstAccountType
import com.myfinances.onboarding.domain.SetupResult

/**
 * Where the wizard is, matching the reference design (`Onboarding.dc.html` in
 * the Claude Design project) rather than [SetupResult.Step], which enumerates
 * what the USE CASE does internally (seed categories, create account, persist
 * currency, create income source). Those are not screens: [Account] and
 * [Source] each fill one field and the whole sequence runs as one transaction
 * when [Source] is left or skipped.
 *
 * [AccountIntro] and [SourceIntro] are the reference's own hand-off cards —
 * icon, "Paso N de 3", a paragraph naming what comes next, and a single CTA
 * into the real form ([Account]/[Source]). They exist as distinct steps
 * rather than folded into the form itself because that paragraph is what a
 * PREVIOUS pass of this screen collapsed into `AccountEdit.dc.html`'s own
 * minimal header, which the reference never does — the hand-off text belongs
 * on its own screen, not the form's.
 *
 * [Error] is reached only from that one transaction failing — never a distinct
 * data-entry screen — and its retry re-runs the same transaction rather than
 * sending the user back to re-type anything, since [SetupUseCase] is already
 * safe to re-run from wherever it stopped.
 *
 * Declaration order doubles as the wizard's linear order: [OnboardingScreen]'s
 * step transition compares two steps' `ordinal` to pick the slide direction, and
 * [OnboardingUiState.canGoBack] relies on [Currency]/[AccountIntro]/[Account]/
 * [SourceIntro]/[Source] sitting strictly between [Welcome] and [Error]/[Completed].
 * Reordering this enum reorders the wizard.
 */
enum class OnboardingStep { Welcome, Currency, AccountIntro, Account, SourceIntro, Source, Error, Completed }

/**
 * The raw text the user has typed, before any of it becomes a domain type.
 *
 * Strings, not `Money` and not `AccountType`: a half-typed amount is a normal
 * state of a form and an illegal state for the domain. Parsing happens once, at
 * submission, so the domain never sees "1.0" mid-keystroke and the user never
 * sees an exception for typing.
 */
@Immutable
data class OnboardingForm(
    val accountName: String = "",
    val openingBalance: String = "",
    val baseCurrency: CurrencyCode? = null,
    // The account's OWN currency — deliberately a separate field from
    // [baseCurrency]. That one is what net worth gets reported in; this one is
    // whatever the account actually holds, and the two can differ (a USD base
    // currency with a bolívar or USDT account is the ordinary case this field
    // exists for). `OnboardingViewModel.goToAccount` seeds it from
    // [baseCurrency] as a starting guess the user can change, the one time they
    // are allowed to drift apart — never re-derived from it afterward.
    val accountCurrency: CurrencyCode? = null,
    val accountType: FirstAccountType = FirstAccountType.CASH,
    // Optional balance-alert fields — `AccountEdit.dc.html` asks for these at
    // creation time too, not only from the account screens once the app is open.
    val minimumBalance: String = "",
    val alertEnabled: Boolean = false,
    // A whole percent (100..300, matching `AccountEdit.dc.html`'s own stepper
    // range), not a typed string: the design's own control is a stepper, never
    // free text, so there is no parse-failure state to represent here the way
    // [openingBalance]/[minimumBalance] need one.
    val warningThresholdPercent: Int = defaultWarningThresholdPercent,
    val incomeSourceName: String = "",
    // Optional income-source appearance — `FuenteIngresoEdit.dc.html` asks for
    // both at creation time too. Defaults match that file's own "create" mode.
    val incomeSourceIcon: String = defaultIncomeSourceIcon,
    val incomeSourceColor: String = defaultIncomeSourceColor,
    val incomeSourceSeparateContext: Boolean = false,
)

/** `AccountEdit.dc.html`'s own default alert threshold: warn at 120% of the minimum. */
const val defaultWarningThresholdPercent: Int = 120

/** `FuenteIngresoEdit.dc.html`'s own "create" mode default icon. */
const val defaultIncomeSourceIcon: String = "money"

/** `FuenteIngresoEdit.dc.html`'s own "create" mode default color. */
const val defaultIncomeSourceColor: String = "green"

/**
 * Everything the first-run screen renders.
 *
 * [failedStep] keeps the domain's own [SetupResult.Step] rather than a message.
 * Which step failed is the one thing that tells the user what to retry, and
 * collapsing it into a generic error would throw exactly that away. The screen
 * turns it into words; the state keeps the fact.
 */
@Immutable
data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.Welcome,
    val form: OnboardingForm = OnboardingForm(),
    val isSubmitting: Boolean = false,
    val failedStep: SetupResult.Step? = null,
) {
    /**
     * Whether the SYSTEM back button/gesture should step back instead of exiting
     * the wizard (or the app, since this is the first-run gate with nothing
     * behind it). Only the five linear steps qualify: [Error] has no
     * form to return to — retry is its only way out — and [Completed] is done.
     */
    val canGoBack: Boolean
        get() = step == OnboardingStep.Currency ||
            step == OnboardingStep.AccountIntro ||
            step == OnboardingStep.Account ||
            step == OnboardingStep.SourceIntro ||
            step == OnboardingStep.Source

    /** Whether a base currency has been chosen — gates leaving the Currency step. */
    val currencyStepValid: Boolean
        get() = form.baseCurrency != null

    /**
     * Whether the account fields hold enough to move on — gates leaving the
     * Account step. An amount is required, so a blank field blocks it even
     * though [balanceProblem] deliberately leaves an empty field unmarked.
     */
    val accountStepValid: Boolean
        get() = form.accountName.isNotBlank() &&
            form.openingBalance.toDecimalOrNull() != null &&
            // Delegated to [balanceProblem] rather than re-testing the sign here.
            // Two predicates deciding the same question is how a "-0" balance once
            // ended up refused by this clause while the field itself said nothing
            // was wrong — one predicate, one answer.
            balanceProblem == null &&
            // Optional, so a blank field must not block the step — only a typed
            // value that fails to parse should. Same reasoning as [balanceProblem]
            // being null on a blank field: a field nobody has touched is not a
            // mistake.
            minimumBalanceProblem == null &&
            // Always seeded by `goToAccount` before this step is ever reached, but
            // checked anyway: this getter is the one place both `finishSetup` and
            // the screen's own button trust, and a future caller reaching the
            // Account step some other way must not hand the domain a null currency.
            form.accountCurrency != null

    /**
     * Whether the accumulated form holds enough to build a valid
     * [com.myfinances.onboarding.domain.SetupInput]. Checked again HERE, at the
     * point setup actually runs (leaving Source, or retrying from Error), for
     * the same reason the single-screen guard this replaced existed: the
     * Source step's buttons are one caller, and any future caller that reaches
     * `finishSetup` without walking Currency and Account first must not hand
     * the domain a form neither step would have accepted.
     *
     * The `step` clause is carried over from that same guard, not dropped —
     * setup can now start from three different steps instead of one ([SourceIntro]'s
     * own "Saltar por ahora" skips straight to it without ever visiting the real
     * form), but a completed wizard calling `finishSetup` again is exactly the case
     * the old guard existed to refuse, and `currencyStepValid && accountStepValid`
     * alone says nothing about `step`: both stay true on the Completed step too.
     */
    val formIsValid: Boolean
        get() = !isSubmitting &&
            (step == OnboardingStep.SourceIntro || step == OnboardingStep.Source || step == OnboardingStep.Error) &&
            currencyStepValid &&
            accountStepValid

    /**
     * What already succeeded before [failedStep], in the fixed order
     * [SetupResult.Step] runs — the reassurance the Error step shows so a
     * retry does not read as starting over. Empty when nothing has failed.
     *
     * The income source's line names it only when [OnboardingForm.incomeSourceName]
     * is non-blank: a user who skipped it never had one to save, and a chip
     * claiming otherwise would be wrong the same way a misordered balance
     * message once was.
     */
    val completedStepLabels: List<String>
        get() {
            val failed = failedStep ?: return emptyList()
            val order = SetupResult.Step.entries
            val failedIndex = order.indexOf(failed)
            fun before(step: SetupResult.Step) = failedIndex > order.indexOf(step)

            return buildList {
                if (before(SetupResult.Step.CATEGORY_SEED)) add(OnboardingLabels.CATEGORIES_DONE)
                if (before(SetupResult.Step.ACCOUNT)) add(OnboardingLabels.ACCOUNT_DONE)
                if (before(SetupResult.Step.BASE_CURRENCY)) {
                    add(OnboardingLabels.currencyDone(form.baseCurrency?.value.orEmpty()))
                }
                if (before(SetupResult.Step.INCOME_SOURCE) && form.incomeSourceName.isNotBlank()) {
                    add(OnboardingLabels.SOURCE_DONE)
                }
            }
        }

    /**
     * Why the typed balance cannot be used, or null when it is fine.
     *
     * Three CAUSES, not one flag. They fail for unrelated reasons and the fix is
     * different in each, so collapsing them into a single boolean forces one message
     * onto all three — and a user who typed "-5" would be told how to write decimals.
     * A wrong message is the same defect as no message, wearing a hat.
     *
     * Null for an empty field on purpose: a form in progress is not a mistake, and
     * marking it red before the user has typed anything is scolding them for nothing.
     */
    val balanceProblem: BalanceProblem?
        get() {
            val typed = form.openingBalance
            if (typed.isBlank()) return null
            val trimmed = typed.trim()
            val parsed = trimmed.toDecimalOrNull()
            return when {
                // THE SIGN IS DECIDED FIRST, and deliberately before the ambiguity
                // branch. `isAmbiguousGrouping` accepts a leading minus, so ordering
                // these the other way round told someone who typed "-1.500" how to
                // write decimal separators — then, once they had rewritten it as
                // "-1500", told them the real problem for the first time. Two
                // round-trips, the first message wrong.
                //
                // Deciding it first is sound precisely BECAUSE the amount is
                // ambiguous: "-1.500" is either minus one thousand five hundred or
                // minus one and a half, and both readings are negative. The sign is
                // the one thing an unresolvable separator cannot change.
                isNegativeAmount(trimmed) &&
                    (parsed != null || isAmbiguousGrouping(trimmed)) -> BalanceProblem.Negative
                parsed == null && isAmbiguousGrouping(trimmed) -> BalanceProblem.Ambiguous
                parsed == null -> BalanceProblem.NotANumber
                else -> null
            }
        }

    /**
     * Same rule as [balanceProblem], applied to the optional minimum-balance field.
     * A shared cause enum rather than a second one: whichever way this field is
     * wrong, it is wrong for the same three reasons the opening balance can be.
     */
    val minimumBalanceProblem: BalanceProblem?
        get() {
            val typed = form.minimumBalance
            if (typed.isBlank()) return null
            val trimmed = typed.trim()
            val parsed = trimmed.toDecimalOrNull()
            return when {
                isNegativeAmount(trimmed) &&
                    (parsed != null || isAmbiguousGrouping(trimmed)) -> BalanceProblem.Negative
                parsed == null && isAmbiguousGrouping(trimmed) -> BalanceProblem.Ambiguous
                parsed == null -> BalanceProblem.NotANumber
                else -> null
            }
        }
}

/**
 * What is wrong with a typed balance. Kept as a cause rather than a message so the
 * screen owns the wording and the state owns the fact — the same split [failedStep]
 * already makes.
 */
enum class BalanceProblem { Ambiguous, NotANumber, Negative }

/**
 * Whether a typed amount is actually below zero — a leading minus AND a digit that
 * makes it worth something.
 *
 * The minus alone is not enough: "-0" and "-0,00" are zero, and refusing them as
 * "negative" tells the user their zero balance is illegal. Written as a magnitude
 * test rather than a numeric parse because it has to answer for amounts that do NOT
 * parse — "-1.500" is refused as ambiguous, yet its sign is still knowable, which is
 * what lets the caller report the sign instead of the separator.
 */
internal fun isNegativeAmount(trimmed: String): Boolean =
    trimmed.startsWith("-") && trimmed.any { it in '1'..'9' }

/**
 * Parses an amount the user typed, accepting both decimal separators because this
 * app's audience writes "1.000,50" as readily as "1000.50" — and REFUSING the one
 * shape where that same fact makes the answer unknowable, "1.500".
 *
 * Returns null rather than throwing: an unparseable amount is a form the user has
 * not finished, not an error to report. A refused amount reads the same way to the
 * caller, which is the point — the button stays disabled and the user types again.
 */
internal fun String.toDecimalOrNull(): String? {
    val trimmed = trim()
    if (trimmed.isEmpty()) return null

    val lastComma = trimmed.lastIndexOf(',')
    val lastDot = trimmed.lastIndexOf('.')
    val normalized = when {
        // Both separators present: THE LAST ONE IS THE DECIMAL POINT, whichever
        // it is, and the other is grouping. The previous rule assumed the dot
        // was always grouping, which silently read "1,234.56" — ordinary US
        // formatting — as 1.23456, a value a thousand times too small that every
        // downstream check then accepted as a real amount.
        lastComma >= 0 && lastDot >= 0 ->
            if (lastComma > lastDot) {
                trimmed.replace(".", "").replace(',', '.')
            } else {
                trimmed.replace(",", "")
            }
        // A LONE separator with exactly three digits after it is REFUSED, not
        // guessed at. This file's own KDoc says the audience writes "1.000,50" as
        // readily as "1000.50" — which is the evidence that for half of them
        // "1.500" means one thousand five hundred, not one and a half. Reading it
        // as a decimal is the same thousand-fold understatement this function was
        // rewritten to eliminate, and it would be accepted downstream, confirmed
        // with "Todo listo", and visible nowhere.
        //
        // Refusing is the policy the rest of this function already follows:
        // "1.2.3.4" and "1,2.3,4" return null rather than inventing a reading. The
        // submit button stays disabled, the user retypes with a decimal, and their
        // actual intent is known instead of assumed. Guessing on money is how you
        // get it wrong quietly.
        isAmbiguousGrouping(trimmed) -> return null
        lastComma >= 0 -> trimmed.replace(',', '.')
        else -> trimmed
    }
    // Rejected here rather than by the BigDecimal parser so the caller never has
    // to catch: a single leading sign, digits, and at most one decimal point.
    val valid = amountPattern.matches(normalized)
    return if (valid) normalized else null
}

// Compiled once. `canSubmit` reads this on every recomposition, and a Regex built
// inside that getter would be recompiled on each keystroke.
private val amountPattern = Regex("""^-?\d+(\.\d+)?$""")

/**
 * A single separator with exactly three digits behind it and digits in front —
 * "1.500", "1,500", "25.000".
 *
 * Unresolvable by rule: it is grouping in one convention and a decimal in the
 * other, and both are in this app's audience. Two digits ("1,50") or one ("1,5")
 * are not affected — no convention groups by fewer than three.
 */
internal fun isAmbiguousGrouping(value: String): Boolean =
    ambiguousGroupingPattern.matches(value)

private val ambiguousGroupingPattern = Regex("""^-?\d+[.,]\d{3}$""")
