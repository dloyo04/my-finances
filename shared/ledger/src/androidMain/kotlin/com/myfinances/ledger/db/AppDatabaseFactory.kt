package com.myfinances.ledger.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Thrown when building/opening the ledger's [AppDatabase] fails — e.g. a missing or
 * failing migration. Carries the original Room/SQLite exception as [cause] so nothing
 * about the underlying failure is lost.
 */
class LedgerDatabaseException(message: String, cause: Throwable) : Exception(message, cause)

/**
 * Creates an [AppDatabase] instance wired with [BundledSQLiteDriver] for KMP compatibility.
 *
 * [BundledSQLiteDriver] ships its own SQLite binary, so the database works identically
 * on all Android API levels without relying on the system SQLite version.
 *
 * DELIBERATE decision: this builder does NOT call `fallbackToDestructiveMigration()`. In a
 * personal-finance app, silently wiping every account, ledger entry, and posting because a
 * migration hiccupped is strictly worse than surfacing a clear failure — the user's
 * financial history is not disposable. Do NOT add `fallbackToDestructiveMigration()` here
 * to make a migration failure "go away"; fix or add the missing migration instead.
 *
 * Any failure from [Room.databaseBuilder]'s `build()` (e.g. an unsupported/missing
 * migration path) is wrapped in [LedgerDatabaseException] with a descriptive message, so a
 * caller gets an honest, actionable signal instead of a bare Room/SQLite stack trace. Note
 * that Room may open the underlying connection lazily on first query rather than inside
 * `build()` itself; this wrapper cannot catch failures that only surface on first access,
 * but it still catches everything `build()` itself can throw.
 */
fun createAppDatabase(context: Context): AppDatabase {
    try {
        return Room.databaseBuilder<AppDatabase>(
            context = context.applicationContext,
            name = "myfinances.db",
        )
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    } catch (e: Exception) {
        throw LedgerDatabaseException(
            "Failed to open the ledger database and no destructive fallback was applied — " +
                "existing data was left untouched. Original cause: ${e.message}",
            e,
        )
    }
}
