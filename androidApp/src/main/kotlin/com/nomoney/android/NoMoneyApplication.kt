package com.nomoney.android

import android.app.Application
import com.nomoney.android.di.appModules
import com.nomoney.android.preferences.AppPreferences
import com.nomoney.android.widget.NoMoneyWidgetUpdater
import com.nomoney.di.sharedAndroidModules
import com.nomoney.di.sharedModules
import com.nomoney.exchange.sync.ConnectivityRestoredSyncTrigger
import com.nomoney.exchange.usecase.ScheduleExchangeRateSyncUseCase
import com.nomoney.ledger.domain.ActiveProfileConfig
import com.nomoney.ledger.repository.ProfileRepository
import com.nomoney.security.android.SqlCipherDatabaseManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

/**
 * Application entry point. Initializes Koin for dependency injection.
 *
 * The module list lives in `:shared` rather than here so that a second platform wires the
 * same graph instead of a copy of it that drifts. `appModules` is the UI-layer half — the
 * startup gate plus each feature's own module — and follows the same rule: a feature
 * declares its bindings, the app only chooses to load them.
 */
class NoMoneyApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger(Level.ERROR)
            androidContext(this@NoMoneyApplication)
            modules(sharedModules + sharedAndroidModules + appModules)
        }

        // Schedule the periodic exchange-rate sync and start the connectivity-restored
        // trigger — best-effort background sync, never blocks app startup.
        val koin = GlobalContext.get()
        // Encrypt any pre-existing plaintext Room databases atomically before first query.
        koin.get<SqlCipherDatabaseManager>().ensureReadyAndMigrated()
        // Hydrate active workspace/profile and ensure default Personal profile exists.
        val appPrefs = koin.get<AppPreferences>()
        koin.get<ActiveProfileConfig>().selectProfile(appPrefs.activeProfileId.value)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { koin.get<ProfileRepository>().ensureDefaultProfile() }
        }
        koin.get<ScheduleExchangeRateSyncUseCase>().invoke()
        koin.get<ConnectivityRestoredSyncTrigger>().start()
        NoMoneyWidgetUpdater.updateAllAsync(this)
    }
}
