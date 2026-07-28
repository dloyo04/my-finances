package com.myfinances.feature.onboarding

import androidx.compose.runtime.Immutable
import com.myfinances.money.CurrencyCode
import com.myfinances.onboarding.domain.SetupResult

/**
 * Where the wizard is. Deliberately NOT derived from
 * [SetupResult.Step], which enumerates what the USE CASE does internally
 * (seed categories, create account, persist currency, create income source).
 * Those are not screens: the user fills one form and the four run as one
 * transaction. Mapping them 1:1 would invent three screens nobody designed.
 */
enum class OnboardingStep { Account, Completed }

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
    val incomeSourceName: String = "",
)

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
    val step: OnboardingStep = OnboardingStep.Account,
    val form: OnboardingForm = OnboardingForm(),
    val isSubmitting: Boolean = false,
    val failedStep: SetupResult.Step? = null,
) {
    /**
     * Whether the form holds enough to build a valid [com.myfinances.onboarding.domain.SetupInput].
     *
     * Computed rather than stored, so it cannot fall out of sync with [form] —
     * a stored flag would need updating at every edit site and would eventually
     * miss one.
     */
    val canSubmit: Boolean
        get() = !isSubmitting &&
            form.accountName.isNotBlank() &&
            form.baseCurrency != null &&
            form.openingBalance.toDecimalOrNull() != null
}

/**
 * Parses an amount the user typed, accepting both decimal separators because
 * this app's audience writes "1.000,50" as readily as "1000.50".
 *
 * Returns null rather than throwing: an unparseable amount is a form the user
 * has not finished, not an error to report.
 */
internal fun String.toDecimalOrNull(): String? {
    val trimmed = trim()
    if (trimmed.isEmpty()) return null
    val normalized = when {
        trimmed.contains(',') && trimmed.contains('.') ->
            trimmed.replace(".", "").replace(',', '.')
        trimmed.contains(',') -> trimmed.replace(',', '.')
        else -> trimmed
    }
    // Rejected here rather than by the BigDecimal parser so the caller never has
    // to catch: a single leading sign, digits, and at most one decimal point.
    val valid = Regex("""^-?\d+(\.\d+)?$""").matches(normalized)
    return if (valid) normalized else null
}
