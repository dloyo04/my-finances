package com.nomoney.categorization.di

import com.nomoney.categorization.db.CategorizationDatabase
import com.nomoney.categorization.db.createCategorizationDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Android-specific Koin module that provides [CategorizationDatabase] using the platform
 * context.
 *
 * This is separated from the common [com.nomoney.categorization.di.categorizationModule]
 * because Room requires an Android Context to locate the database file. The common module
 * handles business-layer dependencies; this module handles the infrastructure-layer singleton.
 */
val categorizationAndroidModule = module {
    single<CategorizationDatabase> {
        createCategorizationDatabase(context = androidContext(), openHelperFactory = getOrNull())
    }
}
