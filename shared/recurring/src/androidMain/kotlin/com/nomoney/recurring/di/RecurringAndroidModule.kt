package com.nomoney.recurring.di

import com.nomoney.recurring.db.RecurringDatabase
import com.nomoney.recurring.db.createRecurringDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Android-specific Koin module that provides [RecurringDatabase] using the platform context.
 *
 * This is separated from the common [com.nomoney.recurring.di.recurringModule] because
 * Room requires an Android Context to locate the database file. The common module handles
 * business-layer dependencies; this module handles the infrastructure-layer singleton.
 */
val recurringAndroidModule = module {
    single<RecurringDatabase> {
        createRecurringDatabase(context = androidContext(), openHelperFactory = getOrNull())
    }
}
