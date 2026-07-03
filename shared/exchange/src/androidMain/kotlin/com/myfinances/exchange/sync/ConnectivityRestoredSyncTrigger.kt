package com.myfinances.exchange.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Triggers an exchange-rate [ExchangeRateSyncManager.sync] whenever the
 * device gains an internet-capable network connection.
 *
 * Uses `sync()` (not `requestImmediateSync()`) deliberately: it still
 * respects [ExchangeRateSyncManager]'s connectivity gate/mutex, it just
 * gives the app a chance to catch up sooner than the next periodic window
 * after being offline (reducing the window [RateFreshnessPolicy] would
 * otherwise classify as stale).
 *
 * Simplification vs. a true "restored after being offline" signal:
 * [ConnectivityManager.NetworkCallback.onAvailable] fires on every new
 * network becoming available (including switching Wi-Fi networks while
 * already online), not only after a genuine offline period. This is
 * acceptable here because [ExchangeRateSyncManager]'s single-flight
 * coalescing and `RecordExchangeRateQuoteUseCase`'s per-day upsert make
 * redundant syncs cheap and side-effect-free.
 */
class ConnectivityRestoredSyncTrigger(
    private val context: Context,
    private val scope: CoroutineScope,
    private val syncManager: ExchangeRateSyncManager,
) {

    private val connectivityManager
        get() = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            scope.launch { syncManager.sync() }
        }
    }

    fun start() {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivityManager.registerNetworkCallback(request, callback)
    }

    fun stop() {
        connectivityManager.unregisterNetworkCallback(callback)
    }
}
