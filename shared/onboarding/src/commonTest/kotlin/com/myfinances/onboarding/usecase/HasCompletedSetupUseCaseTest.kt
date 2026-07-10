package com.myfinances.onboarding.usecase

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HasCompletedSetupUseCaseTest {

    @Test
    fun `invoke returns true when setup has been completed`() = runTest {
        val repository = FakeOnboardingStateRepository(initialSetupComplete = true)
        val useCase = HasCompletedSetupUseCase(repository)

        assertTrue(useCase())
    }

    @Test
    fun `invoke returns false when setup has not been completed`() = runTest {
        val repository = FakeOnboardingStateRepository(initialSetupComplete = false)
        val useCase = HasCompletedSetupUseCase(repository)

        assertFalse(useCase())
    }
}
