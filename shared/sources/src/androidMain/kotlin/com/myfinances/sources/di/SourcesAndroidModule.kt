package com.myfinances.sources.di

import com.myfinances.sources.db.SourcesDatabase
import com.myfinances.sources.db.createSourcesDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Android-specific Koin module that provides [SourcesDatabase] using the platform context.
 *
 * This is separated from the common [com.myfinances.sources.di.sourcesModule] because Room
 * requires an Android Context to locate the database file. The common module handles
 * business-layer dependencies; this module handles the infrastructure-layer singleton.
 */
val sourcesAndroidModule = module {
    single<SourcesDatabase> {
        createSourcesDatabase(context = androidContext())
    }
}
