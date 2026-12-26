package com.voyaword.app.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Whether the phone really reaches the internet. A Wi-Fi network that still waits for a login page
 * does not count: Android marks a network as validated only after it got an answer from outside.
 */
class Internet(context: Context) {
    private val manager = context.getSystemService(ConnectivityManager::class.java)

    val online: Flow<Boolean> = callbackFlow {
        trySend(isOnline())
        val callback = object : ConnectivityManager.NetworkCallback() {
            private var reaches = false
            private var blocked = false

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                reaches = capabilities.reachesInternet()
                trySend(reaches && !blocked)
            }

            // Android 10 and later: the phone has internet, but keeps this app from using it.
            override fun onBlockedStatusChanged(network: Network, isBlocked: Boolean) {
                blocked = isBlocked
                trySend(reaches && !blocked)
            }

            override fun onLost(network: Network) {
                reaches = false
                trySend(false)
            }
        }
        manager.registerDefaultNetworkCallback(callback)
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }.conflate().distinctUntilChanged()

    fun isOnline(): Boolean = manager.getNetworkCapabilities(manager.activeNetwork)?.reachesInternet() == true

    /** Asks Android to test the connection again; the answer arrives through [online]. */
    fun recheck() {
        manager.activeNetwork?.let { manager.reportNetworkConnectivity(it, !isOnline()) }
    }

    private fun NetworkCapabilities.reachesInternet() =
        hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
