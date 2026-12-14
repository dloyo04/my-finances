package com.nomoney.onboarding.di

import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.nomoney.categorization.di.categorizationAndroidModule
import com.nomoney.categorization.di.categorizationModule
import com.nomoney.ledger.db.AppDatabase
import com.nomoney.ledger.db.createAppDatabase
import com.nomoney.ledger.di.ledgerModule
import com.nomoney.ledger.diagnostics.DataCorruptionReporter
import com.nomoney.onboarding.usecase.HasCompletedSetupUseCase
import com.nomoney.onboarding.usecase.HydrateBaseCurrencyUseCase
import com.nomoney.onboarding.usecase.SetupUseCase
import com.nomoney.sources.di.sourcesAndroidModule
import com.nomoney.sources.di.sourcesModule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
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
 *
 * Uses [testLedgerAndroidModule] in place of the production `ledgerAndroidModule`: resolving
 * these use cases resolves the real [AppDatabase] singleton, which now eagerly forces its
 * first connection open (see `createAppDatabase`'s KDoc). The production module hardcodes
 * `BundledSQLiteDriver`, which has no native binary under Robolectric/JVM, so this test
 * substitutes [AndroidSQLiteDriver] the same way `AppDatabaseFactoryTest` does — this test is
 * a DI-graph smoke test, not a driver test.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnboardingDiGraphTest {

    private val testLedgerAndroidModule = module {
        single<AppDatabase> {
            createAppDatabase(context = androidContext(), driver = AndroidSQLiteDriver())
        }
        // Stands in for the real ledgerAndroidModule, so it must supply every platform
        // binding ledgerModule resolves — not just the database.
        single<DataCorruptionReporter> { DataCorruptionReporter { } }
    }

    @Test
    fun `onboarding module graph resolves every public use case`() {
        val app = koinApplication {
            androidContext(ApplicationProvider.getApplicationContext())
            modules(
                ledgerModule,
                testLedgerAndroidModule,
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
