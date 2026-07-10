package com.myfinances.onboarding.domain

/**
 * Outcome of [SetupUseCase]: either every step succeeded, or a specific step failed
 * (R-ONB-03 — the caller must be able to report which step failed).
 */
sealed interface SetupResult {

    /** All setup steps completed successfully, including marking setup complete. */
    data object Success : SetupResult

    /** The steps [SetupUseCase] runs, in order. */
    enum class Step {
        CATEGORY_SEED,
        ACCOUNT,
        BASE_CURRENCY,
        INCOME_SOURCE,
    }

    /** Setup stopped at [step]; [cause] is the thrown exception, if any triggered the failure. */
    data class FailedAt(val step: Step, val cause: Throwable? = null) : SetupResult
}
