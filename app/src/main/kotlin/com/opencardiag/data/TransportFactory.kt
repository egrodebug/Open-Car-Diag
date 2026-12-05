package com.opencardiag.data

import com.opencardiag.core.obd.transport.ObdTransport

/** A paired Bluetooth adapter, by MAC address and display name. */
data class AdapterInfo(
    val address: String,
    val name: String,
)

sealed interface ConnectionSource {
    data object Demo : ConnectionSource

    data class Bluetooth(
        val adapter: AdapterInfo,
    ) : ConnectionSource
}

/** What the phone's Bluetooth can offer right now. */
sealed interface AdapterAvailability {
    data object NoBluetooth : AdapterAvailability

    data object NeedsPermission : AdapterAvailability

    data object BluetoothOff : AdapterAvailability

    data class Ready(
        val adapters: List<AdapterInfo>,
    ) : AdapterAvailability
}

/** Opens links to OBD adapters. The Android implementation is [BluetoothTransportFactory]; tests use fakes. */
interface TransportFactory {
    fun availability(): AdapterAvailability

    /** @throws java.io.IOException when the link can't be opened. */
    suspend fun open(source: ConnectionSource): ObdTransport
}
