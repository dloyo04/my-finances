package com.myfinances.ledger.diagnostics

/**
 * Port over the platform's diagnostic channel, for data that survived a read but arrived
 * corrupt.
 *
 * A corrupt row is recovered rather than thrown (see `toDomainOrRecover`), so nothing
 * downstream notices it — which makes reporting the only trace that it happened. commonMain
 * has no logging facility of its own, so the destination is the platform's to choose:
 * Android sends it to Logcat, and a crash reporter can be attached behind the same port.
 *
 * Implementations must not throw: a reporter that fails would take down the very read this
 * recovery exists to protect.
 */
fun interface DataCorruptionReporter {

    /** Reports a recovered corruption, described in full by [message]. */
    fun report(message: String)
}
