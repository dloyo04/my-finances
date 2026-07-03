package com.myfinances.exchange.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RateFreshnessPolicyTest {

    private val policy = RateFreshnessPolicy()
    private val today = LocalDate(2024, 6, 10)

    @Test
    fun `same-day quote classifies as Fresh`() {
        assertEquals(RateFreshnessLevel.FRESH, policy.classify(today, today))
    }

    @Test
    fun `future effectiveDate classifies as Fresh`() {
        val future = LocalDate(2024, 6, 11)
        assertEquals(RateFreshnessLevel.FRESH, policy.classify(future, today))
    }

    @Test
    fun `one day old quote classifies as StaleWarning`() {
        val quoteDate = LocalDate(2024, 6, 9)
        assertEquals(RateFreshnessLevel.STALE_WARNING, policy.classify(quoteDate, today))
    }

    @Test
    fun `two days old quote classifies as Incident`() {
        val quoteDate = LocalDate(2024, 6, 8)
        assertEquals(RateFreshnessLevel.INCIDENT, policy.classify(quoteDate, today))
    }

    @Test
    fun `six days old quote classifies as Incident`() {
        val quoteDate = LocalDate(2024, 6, 4)
        assertEquals(RateFreshnessLevel.INCIDENT, policy.classify(quoteDate, today))
    }

    @Test
    fun `seven days old quote classifies as HardFailure`() {
        val quoteDate = LocalDate(2024, 6, 3)
        assertEquals(RateFreshnessLevel.HARD_FAILURE, policy.classify(quoteDate, today))
    }

    @Test
    fun `far past quote classifies as HardFailure`() {
        val quoteDate = LocalDate(2024, 1, 1)
        assertEquals(RateFreshnessLevel.HARD_FAILURE, policy.classify(quoteDate, today))
    }

    @Test
    fun `Fresh and StaleWarning can be used for conversion`() {
        assertTrue(policy.canBeUsedForConversion(RateFreshnessLevel.FRESH))
        assertTrue(policy.canBeUsedForConversion(RateFreshnessLevel.STALE_WARNING))
    }

    @Test
    fun `Incident and HardFailure cannot be used for conversion`() {
        assertFalse(policy.canBeUsedForConversion(RateFreshnessLevel.INCIDENT))
        assertFalse(policy.canBeUsedForConversion(RateFreshnessLevel.HARD_FAILURE))
    }
}
