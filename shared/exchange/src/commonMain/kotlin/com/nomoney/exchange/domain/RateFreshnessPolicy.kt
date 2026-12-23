package com.nomoney.exchange.domain

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.hours

/**
 * Classification of how stale a quote is, relative to "now".
 *
 * Boundaries mirror the v1.1 spec's hour-based freshness table, expressed in
 * whole days since [ExchangeRateQuote.effectiveDate] carries no time-of-day:
 * - [FRESH]: age 0 days (< 24h in the original spec).
 * - [STALE_WARNING]: age 1 day (24h-48h).
 * - [INCIDENT]: age 2-6 days (48h-7d).
 * - [HARD_FAILURE]: age 7+ days (> 7d).
 */
enum class RateFreshnessLevel {
    FRESH,
    STALE_WARNING,
    INCIDENT,
    HARD_FAILURE,
}

/**
 * Pure domain service that classifies a quote's age and decides whether it
 * is trustworthy enough to feed [ExchangeRateService.convert].
 *
 * Takes "now" as a parameter (never calls a clock internally) so it stays
 * pure and deterministically testable, mirroring [ExchangeRateService]'s
 * `onDate` parameter convention.
 */
class RateFreshnessPolicy {

    /** Account display requires a verified source timestamp less than 24 hours old. */
    fun isEligibleForAccountDisplay(verifiedAt: Instant?, now: Instant): Boolean =
        verifiedAt != null && verifiedAt <= now && now - verifiedAt < 24.hours

    /**
     * Classifies the age of [effectiveDate] as of [now] into a [RateFreshnessLevel].
     *
     * If [effectiveDate] is in the future relative to [now] (e.g. clock skew,
     * or a not-yet-effective manual entry), it is treated as [FRESH].
     */
    fun classify(effectiveDate: LocalDate, now: LocalDate): RateFreshnessLevel {
        val ageInDays = now.toEpochDays() - effectiveDate.toEpochDays()
        return when {
            ageInDays <= 0L -> RateFreshnessLevel.FRESH
            ageInDays == 1L -> RateFreshnessLevel.STALE_WARNING
            ageInDays in 2L..6L -> RateFreshnessLevel.INCIDENT
            else -> RateFreshnessLevel.HARD_FAILURE
        }
    }

    /**
     * Whether a quote classified as [level] may still be used for currency
     * conversion.
     *
     * Per the spec's freshness table, [FRESH] and [STALE_WARNING] quotes may
     * still be used to convert (with a staleness warning shown to the user,
     * a UI concern out of scope here). [INCIDENT] and [HARD_FAILURE] quotes
     * block conversion — they only differ from each other in display
     * treatment, not in usability.
     */
    fun canBeUsedForConversion(level: RateFreshnessLevel): Boolean =
        level == RateFreshnessLevel.FRESH || level == RateFreshnessLevel.STALE_WARNING
}
