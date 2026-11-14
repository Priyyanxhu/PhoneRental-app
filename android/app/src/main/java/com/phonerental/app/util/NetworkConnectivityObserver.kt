package com.phonerental.app.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

enum class NetworkConnectivityState {
    CONNECTED,           // 1. Internet available hai.
    DISCONNECTED,        // 2. Internet connection nahi hai.
    CONNECTING,          // 3. Internet connect hone ki process mein hai.
    RECONNECTING,        // 4. Internet disconnect hone ke baad reconnect ho raha hai.
    SLOW_INTERNET,       // 5. Connection hai, lekin speed slow hai.
    NO_INTERNET_ACCESS,  // 6. Wi-Fi connected hai, lekin internet access nahi hai.
    NETWORK_ERROR        // 7. Network request fail ho gayi.
}

class NetworkConnectivityObserver(context: Context) {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun observe(): Flow<NetworkConnectivityState> = callbackFlow {
        var hadConnection = false

        val initialNetwork = connectivityManager.activeNetwork
        val initialCaps = connectivityManager.getNetworkCapabilities(initialNetwork)
        val initialState = when {
            initialCaps == null -> NetworkConnectivityState.DISCONNECTED
            !initialCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> NetworkConnectivityState.DISCONNECTED
            !initialCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) -> NetworkConnectivityState.NO_INTERNET_ACCESS
            initialCaps.linkDownstreamBandwidthKbps in 1..400 -> NetworkConnectivityState.SLOW_INTERNET
            else -> {
                hadConnection = true
                NetworkConnectivityState.CONNECTED
            }
        }
        trySend(initialState)

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                super.onAvailable(network)
                if (hadConnection) {
                    trySend(NetworkConnectivityState.RECONNECTING)
                } else {
                    trySend(NetworkConnectivityState.CONNECTING)
                }
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                super.onCapabilitiesChanged(network, networkCapabilities)
                val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                val isValidated = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                val bandwidth = networkCapabilities.linkDownstreamBandwidthKbps

                val state = when {
                    !hasInternet -> NetworkConnectivityState.DISCONNECTED
                    !isValidated -> NetworkConnectivityState.NO_INTERNET_ACCESS
                    bandwidth in 1..400 -> NetworkConnectivityState.SLOW_INTERNET
                    else -> {
                        hadConnection = true
                        NetworkConnectivityState.CONNECTED
                    }
                }
                trySend(state)
            }

            override fun onLost(network: Network) {
                super.onLost(network)
                hadConnection = true
                trySend(NetworkConnectivityState.DISCONNECTED)
            }

            override fun onUnavailable() {
                super.onUnavailable()
                trySend(NetworkConnectivityState.DISCONNECTED)
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        connectivityManager.registerNetworkCallback(request, callback)

        awaitClose {
            try {
                connectivityManager.unregisterNetworkCallback(callback)
            } catch (_: Exception) {}
        }
    }.distinctUntilChanged()
}

