package com.myfinances.onboarding.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class SetupResultTest {

    @Test
    fun `Success is a singleton`() {
        assertEquals(SetupResult.Success, SetupResult.Success)
    }

    @Test
    fun `FailedAt carries the failing step and no cause by default`() {
        val result = SetupResult.FailedAt(SetupResult.Step.BASE_CURRENCY)

        assertEquals(SetupResult.Step.BASE_CURRENCY, result.step)
        assertNull(result.cause)
    }

    @Test
    fun `FailedAt carries the failing step and cause when provided`() {
        val cause = IllegalStateException("boom")

        val result = SetupResult.FailedAt(SetupResult.Step.INCOME_SOURCE, cause)

        assertEquals(SetupResult.Step.INCOME_SOURCE, result.step)
        assertEquals(cause, result.cause)
    }

    @Test
    fun `FailedAt instances with the same step and cause are equal`() {
        val first = SetupResult.FailedAt(SetupResult.Step.ACCOUNT)
        val second = SetupResult.FailedAt(SetupResult.Step.ACCOUNT)

        assertEquals(first, second)
    }

    @Test
    fun `SetupResult is a sealed hierarchy of Success and FailedAt`() {
        val results: List<SetupResult> = listOf(
            SetupResult.Success,
            SetupResult.FailedAt(SetupResult.Step.CATEGORY_SEED),
        )

        assertIs<SetupResult.Success>(results[0])
        assertIs<SetupResult.FailedAt>(results[1])
    }
}
