package com.myfinances.exchange.usecase

import com.myfinances.exchange.sync.BackgroundWorkPort
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

class ScheduleExchangeRateSyncUseCaseTest {

    private class FakeBackgroundWorkPort : BackgroundWorkPort {
        var schedulePeriodicSyncCalled = false

        override fun schedulePeriodicSync() {
            schedulePeriodicSyncCalled = true
        }

        override fun cancelPeriodicSync() {
            // No-op for this test
        }

        override fun requestImmediateSync() {
            // No-op for this test
        }
    }

    @Test
    fun `invoke delegates to backgroundWorkPort schedulePeriodicSync`() = runTest {
        val backgroundWorkPort = FakeBackgroundWorkPort()
        val useCase = ScheduleExchangeRateSyncUseCase(backgroundWorkPort)

        useCase()

        assertTrue(backgroundWorkPort.schedulePeriodicSyncCalled)
    }
}
