package com.nomoney.security.android

import android.content.Context
import android.util.Log
import androidx.sqlite.db.SupportSQLiteOpenHelper
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File

/**
 * Coordinates SQLCipher 4 native library loading, one-time safe in-place migration
 * of any pre-existing plaintext Room databases, and [SupportOpenHelperFactory] creation.
 *
 * Migration safety invariants:
 * - Detects plaintext SQLite files strictly via the 16-byte `"SQLite format 3\u0000"` header.
 * - Exports via `sqlcipher_export` to a sibling `.enc` file, verifies `PRAGMA integrity_check == "ok"`,
 *   and ONLY THEN swaps the file while keeping a temporary `.bak` until rename succeeds.
 * - Never wipes or deletes user data on error.
 */
class SqlCipherDatabaseManager(
    private val context: Context,
    private val keystoreCrypto: KeystoreCrypto,
) {

    @Volatile
    private var initialized = false

    private val databaseNames = listOf(
        "nomoney.db",
        "nomoney-categorization.db",
        "nomoney-sources.db",
        "nomoney-exchange.db",
        "nomoney-recurring.db",
        "nomoney-budgets.db",
        "nomoney-goals.db",
        "nomoney-onboarding.db",
    )

    @Synchronized
    fun ensureReadyAndMigrated() {
        if (initialized) return
        System.loadLibrary("sqlcipher")
        val dek = keystoreCrypto.getOrCreateDatabaseKey()
        val hexKey = dek.toHexString()
        databaseNames.forEach { dbName ->
            migrateIfPlaintext(context.getDatabasePath(dbName), dek, hexKey)
        }
        initialized = true
    }

    fun createOpenHelperFactory(): SupportSQLiteOpenHelper.Factory {
        ensureReadyAndMigrated()
        val dek = keystoreCrypto.getOrCreateDatabaseKey()
        // Pass raw 32-byte key as hex passphrase (64 ASCII chars) matching sqlcipher_export key
        return SupportOpenHelperFactory(dek.toHexString().toByteArray(Charsets.UTF_8))
    }

    private fun migrateIfPlaintext(dbFile: File, dek: ByteArray, hexKey: String) {
        if (!dbFile.exists() || dbFile.length() < 16L) return
        if (!hasPlaintextSqliteHeader(dbFile)) return

        val encryptedTemp = File(dbFile.parentFile, "${dbFile.name}.enc")
        val backupFile = File(dbFile.parentFile, "${dbFile.name}.pre_enc.bak")
        if (encryptedTemp.exists()) encryptedTemp.delete()
        encryptedTemp.parentFile?.mkdirs()
        encryptedTemp.createNewFile()

        Log.i(TAG, "Migrating plaintext database to SQLCipher: ${dbFile.name}")
        val plainDb = SQLiteDatabase.openDatabase(
            dbFile.absolutePath,
            "",
            null,
            SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.CREATE_IF_NECESSARY,
            null,
        )
        val userVersion: Int
        try {
            // Single-connection mode guarantees ATTACH / sqlcipher_export / DETACH run on the same SQLite connection
            plainDb.disableWriteAheadLogging()
            userVersion = plainDb.rawQuery("PRAGMA user_version;", emptyArray()).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
            val escapedPath = encryptedTemp.absolutePath.replace("'", "''")
            val escapedKey = hexKey.replace("'", "''")
            plainDb.execSQL("ATTACH DATABASE '$escapedPath' AS encrypted KEY '$escapedKey';")
            plainDb.rawQuery("SELECT sqlcipher_export('encrypted');", emptyArray()).use { it.moveToFirst() }
            plainDb.execSQL("DETACH DATABASE encrypted;")
        } finally {
            plainDb.close()
        }

        // Open the newly encrypted DB in READWRITE to restore PRAGMA user_version and verify integrity_check
        val verifyDb = SQLiteDatabase.openDatabase(
            encryptedTemp.absolutePath,
            hexKey,
            null,
            SQLiteDatabase.OPEN_READWRITE,
            null,
        )
        val integrity = try {
            verifyDb.execSQL("PRAGMA user_version = $userVersion;")
            verifyDb.rawQuery("PRAGMA integrity_check;", emptyArray()).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else "empty"
            }
        } finally {
            verifyDb.close()
        }
        check(integrity.equals("ok", ignoreCase = true)) {
            encryptedTemp.delete()
            "SQLCipher integrity check failed for ${dbFile.name}: $integrity"
        }

        // Atomic swap with temporary backup
        if (backupFile.exists()) backupFile.delete()
        check(dbFile.renameTo(backupFile)) {
            encryptedTemp.delete()
            "Could not move original ${dbFile.name} to backup before swap"
        }
        if (!encryptedTemp.renameTo(dbFile)) {
            backupFile.renameTo(dbFile)
            error("Could not move encrypted temp file into place for ${dbFile.name}")
        }

        // Clean up stale plaintext WAL/SHM sidecars and temporary backup
        File(dbFile.parentFile, "${dbFile.name}-wal").delete()
        File(dbFile.parentFile, "${dbFile.name}-shm").delete()
        backupFile.delete()
        Log.i(TAG, "Successfully encrypted database: ${dbFile.name}")
    }

    private fun hasPlaintextSqliteHeader(file: File): Boolean {
        val header = ByteArray(16)
        val read = file.inputStream().use { it.read(header) }
        return read == 16 && header.contentEquals(SQLITE_PLAIN_HEADER)
    }

    private fun ByteArray.toHexString(): String =
        joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xFF) }

    companion object {
        private const val TAG = "NoMoneySqlCipher"
        private val SQLITE_PLAIN_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
    }
}
