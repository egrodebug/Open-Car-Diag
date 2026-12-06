package com.opencardiag.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.opencardiag.core.obd.transport.ObdTransport
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Opens a TCP link to a Wi-Fi ELM327 adapter. These adapters run their own access point without internet, so Android
 * keeps mobile data as the default network; the socket is therefore bound to the Wi-Fi network explicitly. Without a
 * Wi-Fi network (an emulator talking to a simulator on the host, say) it falls back to the default network.
 */
internal class WifiConnector(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val connectivity: ConnectivityManager? = context.getSystemService(ConnectivityManager::class.java)

    suspend fun open(source: ConnectionSource.Wifi): ObdTransport {
        val network = wifiNetwork()
        return withContext(ioDispatcher) {
            val address = network?.getByName(source.host) ?: InetAddress.getByName(source.host)
            val socket = network?.socketFactory?.createSocket() ?: Socket()
            try {
                socket.tcpNoDelay = true
                socket.connect(InetSocketAddress(address, source.port), CONNECT_TIMEOUT_MS)
            } catch (e: IOException) {
                closeQuietly(socket)
                throw e
            }
            StreamTransport(socket.getInputStream(), socket.getOutputStream(), socket, ioDispatcher, "Wi-Fi")
        }
    }

    /** The first Wi-Fi network Android reports, internet or not; null if none shows up in time. */
    private suspend fun wifiNetwork(): Network? {
        val manager = connectivity ?: return null
        val found = CompletableDeferred<Network>()
        val callback =
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    found.complete(network)
                }
            }
        val request =
            NetworkRequest
                .Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
        manager.registerNetworkCallback(request, callback)
        return try {
            withTimeoutOrNull(NETWORK_WAIT_MS) { found.await() }
        } finally {
            manager.unregisterNetworkCallback(callback)
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 5_000
        const val NETWORK_WAIT_MS = 1_500L
    }
}
