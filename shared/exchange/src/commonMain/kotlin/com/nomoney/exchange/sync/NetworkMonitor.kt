package com.nomoney.exchange.sync

/**
 * Minimal connectivity port. The `androidMain` actual implementation is
 * backed by `ConnectivityManager`.
 */
interface NetworkMonitor {
    /** Whether the device currently has a network connection with internet capability. */
    fun isConnected(): Boolean
}
