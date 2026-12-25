package com.nomoney.ledger.di

import android.content.Context
import com.nomoney.ledger.db.AppDatabase
import com.nomoney.ledger.db.createAppDatabase
import com.nomoney.ledger.diagnostics.AndroidLogDataCorruptionReporter
import com.nomoney.ledger.diagnostics.DataCorruptionReporter
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Android-specific Koin module that provides the platform bindings [ledgerModule] resolves
 * but cannot supply: [AppDatabase], which Room can only build from an Android Context, and
 * [DataCorruptionReporter], which needs a real logging facility to send anything anywhere.
 *
 * The common module handles business-layer dependencies; this module handles the
 * infrastructure-layer singletons.
 */
val ledgerAndroidModule = module {
    single<AppDatabase> {
        createAppDatabase(context = androidContext(), openHelperFactory = getOrNull())
    }
    single<DataCorruptionReporter> { AndroidLogDataCorruptionReporter() }
}
