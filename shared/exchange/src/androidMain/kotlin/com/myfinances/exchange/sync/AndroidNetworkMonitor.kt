package com.myfinances.exchange.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/** [NetworkMonitor] backed by Android's [ConnectivityManager]. */
internal class AndroidNetworkMonitor(private val context: Context) : NetworkMonitor {

    override fun isConnected(): Boolean {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
