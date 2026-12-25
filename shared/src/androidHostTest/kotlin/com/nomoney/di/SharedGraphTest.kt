package com.nomoney.di

import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.nomoney.backup.usecase.CreateBackupUseCase
import com.nomoney.backup.usecase.RestoreBackupUseCase
import com.nomoney.ledger.db.AppDatabase
import com.nomoney.ledger.db.createAppDatabase
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.ledger.usecase.CreateTransactionUseCase
import com.nomoney.ledger.usecase.EditTransferUseCase
import com.nomoney.onboarding.usecase.SetupUseCase
import com.nomoney.reporting.domain.DashboardService
import com.nomoney.reporting.usecase.GetDashboardHomeUseCase
import com.nomoney.reporting.usecase.GetEntryFormUseCase
import com.nomoney.reporting.usecase.GetOfficialCrossRateUseCase
import com.nomoney.reporting.usecase.GetTransactionDetailUseCase
import com.nomoney.reporting.usecase.GetTransactionEditFormUseCase
import com.nomoney.reporting.usecase.GetTransactionsListUseCase
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertNotNull

/**
 * Boots the exact module list `NoMoneyApplication` loads and resolves across it.
 *
 * The per-capability DI tests each substitute their own stand-in for `ledgerAndroidModule`,
 * so none of them can catch a platform binding that every capability needs and no module
 * provides — the app would resolve it for the first time on a user's device. This test
 * loads `sharedModules + sharedAndroidModules` verbatim instead.
 *
 * Only the SQLite driver is overridden: `createAppDatabase` hardcodes `BundledSQLiteDriver`,
 * whose native binary does not exist on the JVM/Robolectric host (see `AppDatabaseFactoryTest`).
 * Everything else — every module, every binding, every wiring — is what ships.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SharedGraphTest {

    private val hostDriverOverride = module {
        single<AppDatabase> {
            createAppDatabase(context = androidContext(), driver = AndroidSQLiteDriver())
        }
    }

    @Test
    fun `the module list the app loads resolves a use case from every capability`() {
        val app = koinApplication {
            androidContext(ApplicationProvider.getApplicationContext())
            modules(sharedModules + sharedAndroidModules + hostDriverOverride)
        }

        assertNotNull(app.koin.get<LedgerEntryRepository>(), "ledger")
        assertNotNull(app.koin.get<CreateTransactionUseCase>(), "ledger use case")
        assertNotNull(app.koin.get<EditTransferUseCase>(), "ledger transfer edit use case")
        assertNotNull(app.koin.get<DashboardService>(), "reporting")
        assertNotNull(app.koin.get<GetDashboardHomeUseCase>(), "reporting dashboard-home query")
        assertNotNull(app.koin.get<GetTransactionsListUseCase>(), "reporting transactions-list query")
        assertNotNull(app.koin.get<GetTransactionDetailUseCase>(), "reporting transaction-detail query")
        assertNotNull(app.koin.get<GetTransactionEditFormUseCase>(), "reporting transaction-edit-form query")
        assertNotNull(app.koin.get<GetEntryFormUseCase>(), "reporting entry-form query")
        assertNotNull(app.koin.get<GetOfficialCrossRateUseCase>(), "reporting official cross-rate query")
        assertNotNull(app.koin.get<SetupUseCase>(), "onboarding")
        assertNotNull(app.koin.get<CreateBackupUseCase>(), "backup")
        assertNotNull(app.koin.get<RestoreBackupUseCase>(), "backup restore")

        app.close()
    }
}
