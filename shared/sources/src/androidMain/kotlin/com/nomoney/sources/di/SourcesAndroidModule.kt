package com.nomoney.sources.di

import com.nomoney.sources.db.SourcesDatabase
import com.nomoney.sources.db.createSourcesDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Android-specific Koin module that provides [SourcesDatabase] using the platform context.
 *
 * This is separated from the common [com.nomoney.sources.di.sourcesModule] because Room
 * requires an Android Context to locate the database file. The common module handles
 * business-layer dependencies; this module handles the infrastructure-layer singleton.
 */
val sourcesAndroidModule = module {
    single<SourcesDatabase> {
        createSourcesDatabase(context = androidContext(), openHelperFactory = getOrNull())
    }
}
