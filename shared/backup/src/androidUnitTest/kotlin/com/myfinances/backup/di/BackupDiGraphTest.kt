package com.myfinances.backup.di

import androidx.test.core.app.ApplicationProvider
import com.myfinances.backup.usecase.CreateBackupUseCase
import com.myfinances.backup.usecase.RestoreBackupUseCase
import com.myfinances.budgets.di.budgetsAndroidModule
import com.myfinances.budgets.di.budgetsModule
import com.myfinances.categorization.di.categorizationAndroidModule
import com.myfinances.categorization.di.categorizationModule
import com.myfinances.goals.di.goalsAndroidModule
import com.myfinances.goals.di.goalsModule
import com.myfinances.ledger.di.ledgerAndroidModule
import com.myfinances.ledger.di.ledgerModule
import com.myfinances.recurring.di.recurringAndroidModule
import com.myfinances.recurring.di.recurringModule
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
 * Smoke-tests that the backup Koin module resolves its full dependency graph at boot,
 * alongside every capability module it composes a bundle across (ledger, categorization,
 * sources, recurring, budgets, goals) — see the shared/AGENTS.md backup carve-out.
 *
 * Mirrors [com.myfinances.onboarding.di.OnboardingDiGraphTest]'s approach: build a real,
 * isolated Koin application (not the global instance), resolve every public backup use
 * case from it, then close it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupDiGraphTest {

    @Test
    fun `backup module graph resolves every public use case`() {
        val app = koinApplication {
            androidContext(ApplicationProvider.getApplicationContext())
            modules(
                ledgerModule,
                ledgerAndroidModule,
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
