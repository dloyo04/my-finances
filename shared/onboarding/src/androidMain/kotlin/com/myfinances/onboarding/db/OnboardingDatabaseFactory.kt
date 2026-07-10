package com.myfinances.onboarding.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Creates an [OnboardingDatabase] instance wired with [BundledSQLiteDriver] for KMP
 * compatibility.
 *
 * [BundledSQLiteDriver] ships its own SQLite binary, so the database works identically
 * on all Android API levels without relying on the system SQLite version.
 */
fun createOnboardingDatabase(context: Context): OnboardingDatabase {
    return Room.databaseBuilder<OnboardingDatabase>(
        context = context.applicationContext,
        name = "myfinances-onboarding.db",
    )
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}
