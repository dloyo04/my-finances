package com.myfinances.exchange.sync

class FakeNetworkMonitor(private var connected: Boolean = true) : NetworkMonitor {
    override fun isConnected(): Boolean = connected

    fun setConnected(value: Boolean) {
        connected = value
    }
}
