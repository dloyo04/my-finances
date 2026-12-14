package com.myfinances.android

import android.app.Application
import com.myfinances.android.di.appModules
import com.myfinances.android.preferences.AppPreferences
import com.myfinances.android.widget.BiyuyoWidgetUpdater
import com.myfinances.di.sharedAndroidModules
import com.myfinances.di.sharedModules
import com.myfinances.exchange.sync.ConnectivityRestoredSyncTrigger
import com.myfinances.exchange.usecase.ScheduleExchangeRateSyncUseCase
import com.myfinances.ledger.domain.ActiveProfileConfig
import com.myfinances.ledger.repository.ProfileRepository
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
class MyFinancesApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger(Level.ERROR)
            androidContext(this@MyFinancesApplication)
            modules(sharedModules + sharedAndroidModules + appModules)
        }

        // Schedule the periodic exchange-rate sync and start the connectivity-restored
        // trigger — best-effort background sync, never blocks app startup.
        val koin = GlobalContext.get()
        // Hydrate active workspace/profile and ensure default Personal profile exists.
        val appPrefs = koin.get<AppPreferences>()
        koin.get<ActiveProfileConfig>().selectProfile(appPrefs.activeProfileId.value)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { koin.get<ProfileRepository>().ensureDefaultProfile() }
        }
        koin.get<ScheduleExchangeRateSyncUseCase>().invoke()
        koin.get<ConnectivityRestoredSyncTrigger>().start()
        BiyuyoWidgetUpdater.updateAllAsync(this)
    }
}
