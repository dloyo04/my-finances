package com.myfinances.onboarding.domain

/**
 * Outcome of [SetupUseCase]: either every step succeeded, or a specific step failed
 * The caller must be able to report which step failed.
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

        /**
         * Recording that setup finished. Its own step because it is a real write that
         * can fail on its own: everything the user asked for already landed, and only
         * the flag saying so did not. Without it the last write was the one call in
         * the sequence with no failure channel, so it escaped the use case entirely
         * and crashed the app on the final screen of first-run setup.
         */
        COMPLETION,
    }

    /** Setup stopped at [step]; [cause] is the thrown exception, if any triggered the failure. */
    data class FailedAt(val step: Step, val cause: Throwable? = null) : SetupResult
}
