package com.myfinances.ledger.diagnostics

import android.util.Log

/**
 * Sends recovered data corruption to Logcat at error level.
 *
 * Error level, not warning: a row that reached the database in a shape the domain cannot
 * produce means something upstream — a migration, an external edit — already went wrong, and
 * the read path is only hiding it well enough to keep the app usable.
 *
 * A crash reporter belongs behind this same port; nothing else in the codebase needs to
 * change to add one.
 */
class AndroidLogDataCorruptionReporter : DataCorruptionReporter {

    override fun report(message: String) {
        Log.e(TAG, message)
    }

    private companion object {
        const val TAG = "LedgerDataCorruption"
    }
}
