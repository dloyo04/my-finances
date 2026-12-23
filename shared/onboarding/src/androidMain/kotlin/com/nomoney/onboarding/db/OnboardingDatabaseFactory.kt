package com.nomoney.onboarding.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Creates an [OnboardingDatabase] instance wired with [openHelperFactory] (SQLCipher)
 * when provided, or [BundledSQLiteDriver] otherwise.
 */
fun createOnboardingDatabase(
    context: Context,
    openHelperFactory: SupportSQLiteOpenHelper.Factory? = null,
): OnboardingDatabase {
    val builder = Room.databaseBuilder<OnboardingDatabase>(
        context = context.applicationContext,
        name = "nomoney-onboarding.db",
    ).setQueryCoroutineContext(Dispatchers.IO)
    return (
        if (openHelperFactory != null) builder.openHelperFactory(openHelperFactory)
        else builder.setDriver(BundledSQLiteDriver())
        ).build()
}
