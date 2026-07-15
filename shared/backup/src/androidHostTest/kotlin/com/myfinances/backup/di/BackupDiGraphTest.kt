package com.myfinances.backup.di

import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.myfinances.backup.usecase.CreateBackupUseCase
import com.myfinances.backup.usecase.RestoreBackupUseCase
import com.myfinances.budgets.di.budgetsAndroidModule
import com.myfinances.budgets.di.budgetsModule
import com.myfinances.categorization.di.categorizationAndroidModule
import com.myfinances.categorization.di.categorizationModule
import com.myfinances.goals.di.goalsAndroidModule
import com.myfinances.goals.di.goalsModule
import com.myfinances.ledger.db.AppDatabase
import com.myfinances.ledger.db.createAppDatabase
import com.myfinances.ledger.di.ledgerModule
import com.myfinances.recurring.di.recurringAndroidModule
import com.myfinances.recurring.di.recurringModule
import com.myfinances.sources.di.sourcesAndroidModule
import com.myfinances.sources.di.sourcesModule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertNotNull

/**
 * Smoke-tests that the backup Koin module resolves its full dependency graph at boot,
 * alongside every capability module it composes a bundle across (ledger, categorization,
 * sources, recurring, budgets, goals) — see the shared/AGENTS.md backup carve-out.
 *
 * Mirrors [com.myfinances.onboarding.di.OnboardingDiGraphTest]'s approach: build a real,
 * isolated Koin application (not the global instance), resolve every public backup use
 * case from it, then close it.
 *
 * Uses [testLedgerAndroidModule] in place of the production `ledgerAndroidModule`: resolving
 * [CreateBackupUseCase]/[RestoreBackupUseCase] resolves the real [AppDatabase] singleton,
 * which now eagerly forces its first connection open (see `createAppDatabase`'s KDoc). The
 * production module hardcodes `BundledSQLiteDriver`, which has no native binary under
 * Robolectric/JVM, so this test substitutes [AndroidSQLiteDriver] the same way
 * `AppDatabaseFactoryTest` does — this test is a DI-graph smoke test, not a driver test.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupDiGraphTest {

    private val testLedgerAndroidModule = module {
        single<AppDatabase> {
            createAppDatabase(context = androidContext(), driver = AndroidSQLiteDriver())
        }
    }

    @Test
    fun `backup module graph resolves every public use case`() {
        val app = koinApplication {
            androidContext(ApplicationProvider.getApplicationContext())
            modules(
                ledgerModule,
                testLedgerAndroidModule,
                categorizationModule,
                categorizationAndroidModule,
                sourcesModule,
                sourcesAndroidModule,
                recurringModule,
                recurringAndroidModule,
                budgetsModule,
                budgetsAndroidModule,
                goalsModule,
                goalsAndroidModule,
                backupModule,
            )
        }

        assertNotNull(app.koin.get<CreateBackupUseCase>())
        assertNotNull(app.koin.get<RestoreBackupUseCase>())

        app.close()
    }
}
