package com.myfinances.onboarding.di

import androidx.test.core.app.ApplicationProvider
import com.myfinances.categorization.di.categorizationAndroidModule
import com.myfinances.categorization.di.categorizationModule
import com.myfinances.ledger.di.ledgerAndroidModule
import com.myfinances.ledger.di.ledgerModule
import com.myfinances.onboarding.usecase.HasCompletedSetupUseCase
import com.myfinances.onboarding.usecase.HydrateBaseCurrencyUseCase
import com.myfinances.onboarding.usecase.SetupUseCase
import com.myfinances.sources.di.sourcesAndroidModule
import com.myfinances.sources.di.sourcesModule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.koinApplication
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertNotNull

/**
 * Smoke-tests that the onboarding Koin module(s) resolve their full dependency graph at boot,
 * alongside the ledger, categorization, and sources modules they compose use cases from.
 *
 * Koin's own `Module.verify()` reflection-based checker (from `koin-test`) is not wired into
 * this KMP Android target, so this test instead builds a real, isolated Koin application —
 * separate from any global instance, closed at the end of the test — and resolves every
 * public onboarding use case from it, proving the graph wires end to end without a caller
 * having to be present yet.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnboardingDiGraphTest {

    @Test
    fun `onboarding module graph resolves every public use case`() {
        val app = koinApplication {
            androidContext(ApplicationProvider.getApplicationContext())
            modules(
                ledgerModule,
                ledgerAndroidModule,
                categorizationModule,
                categorizationAndroidModule,
                sourcesModule,
                sourcesAndroidModule,
                onboardingModule,
                onboardingAndroidModule,
            )
        }

        assertNotNull(app.koin.get<SetupUseCase>())
        assertNotNull(app.koin.get<HasCompletedSetupUseCase>())
        assertNotNull(app.koin.get<HydrateBaseCurrencyUseCase>())

        app.close()
    }
}
