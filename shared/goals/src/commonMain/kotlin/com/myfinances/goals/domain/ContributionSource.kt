package com.myfinances.goals.domain

/** Where a [GoalContribution] originated from. */
enum class ContributionSource {
    /** Entered directly by the owner. */
    MANUAL,

    /** Recorded automatically by the system (reserved for future automation; unused in v1). */
    SYSTEM,
}
