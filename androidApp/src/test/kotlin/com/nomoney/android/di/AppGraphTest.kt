package com.nomoney.android.di

import android.app.Application
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.nomoney.di.sharedAndroidModules
import com.nomoney.di.sharedModules
import com.nomoney.feature.ledger.AddEntryMode
import com.nomoney.feature.ledger.AddEntryViewModel
import com.nomoney.feature.ledger.DashboardViewModel
import com.nomoney.feature.ledger.TransactionsListViewModel
import com.nomoney.feature.onboarding.OnboardingViewModel
import com.nomoney.feature.sources.SourceEditViewModel
import com.nomoney.android.startup.StartupViewModel
import com.nomoney.ledger.db.AppDatabase
import com.nomoney.ledger.db.createAppDatabase
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertNotNull

/**
 * Proves the app's real Koin graph can build every ViewModel the composition root
 * asks for.
 *
 * This is not ceremony. Koin resolution is LAZY, so a missing or mis-typed
 * binding is not a compile error — `koinViewModel()` throws at first composition,
 * on a device, in whichever build reaches it first. Nothing else in the test
 * suite loads `appModules` at all.
 *
 * It loads the production lists rather than a hand-picked subset, because the
 * failure being guarded against is precisely a module that was never added to
 * one of them.
 *
 * Follows [com.nomoney.onboarding.di.OnboardingDiGraphTest]'s convention: an
 * isolated `koinApplication`, never the global instance, closed at the end. The
 * database driver is substituted for the same reason it is there — resolving the
 * graph opens the real [AppDatabase], and the production `BundledSQLiteDriver`
 * has no native binary under Robolectric. Loaded last so it wins the override.
 */
@RunWith(RobolectricTestRunner::class)
// A plain Application, not the manifest's `NoMoneyApplication`: that one calls
// `startKoin` in `onCreate`, which would leave a second, global container running
// alongside the isolated one under test.
@Config(sdk = [34], application = Application::class)
class AppGraphTest {

    private val hostSqliteDriver = module {
        // The other capability databases use a helper factory, not the ledger driver.
        single<SupportSQLiteOpenHelper.Factory> { FrameworkSQLiteOpenHelperFactory() }
        single<AppDatabase> {
            createAppDatabase(context = androidContext(), driver = AndroidSQLiteDriver())
        }
    }

    @Test
    fun `the composition root can resolve every view model it asks for`() {
        val app = koinApplication {
            androidContext(ApplicationProvider.getApplicationContext())
            modules(sharedModules + sharedAndroidModules + appModules + hostSqliteDriver)
        }

        // The gate, and the screens it opens. Between them they reach through
        // the whole hexagon: view model -> use case -> port -> Room.
        assertNotNull(app.koin.get<StartupViewModel>())
        assertNotNull(app.koin.get<OnboardingViewModel>())
        assertNotNull(app.koin.get<DashboardViewModel>())
        assertNotNull(app.koin.get<TransactionsListViewModel>())

        app.close()
    }

    /**
     * The income source form takes its id as a Koin parameter, so a plain
     * `get()` in the test above could never reach it. Resolved in create mode:
     * an edit-mode id would launch the form's one-time lookup against the
     * database, and what is guarded here is the graph, not that query.
     */
    @Test
    fun `the composition root can resolve the income source form view model`() {
        val app = koinApplication {
            androidContext(ApplicationProvider.getApplicationContext())
            modules(sharedModules + sharedAndroidModules + appModules + hostSqliteDriver)
        }

        assertNotNull(app.koin.get<SourceEditViewModel> { parametersOf(null) })

        app.close()
    }

    /**
     * The add-entry form takes how it was opened as a Koin parameter, so a plain `get()` could
     * never reach it either. Resolving it walks its two seams (the form query and the create
     * use case) back through reporting and ledger to Room.
     */
    @Test
    fun `the composition root can resolve the add entry form view model`() {
        val app = koinApplication {
            androidContext(ApplicationProvider.getApplicationContext())
            modules(sharedModules + sharedAndroidModules + appModules + hostSqliteDriver)
        }

        assertNotNull(app.koin.get<AddEntryViewModel> { parametersOf(AddEntryMode.Create) })

        app.close()
    }
}
