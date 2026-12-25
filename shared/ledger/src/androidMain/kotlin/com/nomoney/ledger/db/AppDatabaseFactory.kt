package com.nomoney.ledger.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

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
 * Any failure from [Room.databaseBuilder]'s `build()` — or from opening the underlying
 * connection, which Room performs lazily on first access rather than inside `build()`
 * itself (e.g. an unsupported/missing migration path) — is wrapped in
 * [LedgerDatabaseException] with a descriptive message, so a caller gets an honest,
 * actionable signal instead of a bare Room/SQLite stack trace. To catch connection-open
 * failures too, this function eagerly forces that first connection open before returning,
 * instead of leaving it to surface unwrapped whenever a caller happens to run its first
 * query. Because this database is built with `.setDriver(...)` (Room's KMP driver-based
 * API), the legacy `openHelper.writableDatabase` escape hatch is NOT available — it only
 * works for databases built with `.openHelperFactory(...)` and throws
 * `IllegalStateException` here. Instead, a real, cheap, side-effect-free query is run
 * through an actual DAO ([AccountDao.getById] with an id that cannot exist), wrapped in
 * [runBlocking] since this function itself is not suspend. Querying a real table (rather
 * than e.g. a bare `SELECT 1`) is what lets a schema/migration mismatch actually surface
 * here.
 *
 * [driver] defaults to [BundledSQLiteDriver] for production use and is exposed only so
 * tests can substitute [androidx.sqlite.driver.AndroidSQLiteDriver] — the same
 * substitution the rest of this module's tests already rely on because
 * [BundledSQLiteDriver] has no native binary under Robolectric/JVM. Production callers
 * must never pass a non-default driver.
 */
fun createAppDatabase(
    context: Context,
    driver: SQLiteDriver = BundledSQLiteDriver(),
    openHelperFactory: SupportSQLiteOpenHelper.Factory? = null,
): AppDatabase {
    try {
        val builder = Room.databaseBuilder<AppDatabase>(
            context = context.applicationContext,
            name = "nomoney.db",
        )
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
            .setQueryCoroutineContext(Dispatchers.IO)
        val database = (
            if (openHelperFactory != null) {
                builder.openHelperFactory(openHelperFactory)
            } else {
                builder.setDriver(driver)
            }
            ).build()
        // Force the (otherwise lazy) first connection open now, so a migration/open
        // failure surfaces here as a LedgerDatabaseException instead of as a raw
        // Room/SQLite exception the first time a caller runs a query. This database is
        // built with .setDriver(...), so the legacy openHelper.writableDatabase escape
        // hatch is not available here; run a real, harmless DAO query instead.
        runBlocking { database.accountDao().getById(id = "") }
        return database
    } catch (e: Exception) {
        throw LedgerDatabaseException(
            "Failed to open the ledger database and no destructive fallback was applied — " +
                "existing data was left untouched. Original cause: ${e.message}",
            e,
        )
    }
}
