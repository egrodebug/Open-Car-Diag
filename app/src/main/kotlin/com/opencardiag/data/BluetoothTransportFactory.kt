package com.opencardiag.data

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.opencardiag.core.obd.transport.DemoVehicle
import com.opencardiag.core.obd.transport.ObdTransport
import com.opencardiag.core.obd.transport.TransportClosedException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

class BluetoothTransportFactory(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) : TransportFactory {
    private val manager: BluetoothManager? = context.getSystemService(BluetoothManager::class.java)

    private fun hasConnectPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    // Permission is checked by hasConnectPermission() before any call that needs it.
    @SuppressLint("MissingPermission")
    override fun availability(): AdapterAvailability {
        val adapter = manager?.adapter ?: return AdapterAvailability.NoBluetooth
        if (!hasConnectPermission()) return AdapterAvailability.NeedsPermission
        if (!adapter.isEnabled) return AdapterAvailability.BluetoothOff
        val paired =
            adapter.bondedDevices
                .orEmpty()
                .map { AdapterInfo(address = it.address, name = it.name ?: it.address) }
                .sortedBy { it.name }
        return AdapterAvailability.Ready(paired)
    }

    @SuppressLint("MissingPermission")
    override suspend fun open(source: ConnectionSource): ObdTransport =
        when (source) {
            ConnectionSource.Demo -> {
                DemoVehicle().transport()
            }

            is ConnectionSource.Bluetooth -> {
                if (!hasConnectPermission()) throw IOException("BLUETOOTH_CONNECT not granted")
                val adapter = manager?.adapter ?: throw IOException("No Bluetooth")
                withContext(ioDispatcher) {
                    val device = adapter.getRemoteDevice(source.adapter.address)
                    // Discovery slows down and breaks RFCOMM connections.
                    adapter.cancelDiscovery()
                    val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                    try {
                        socket.connect()
                    } catch (e: IOException) {
                        closeQuietly(socket)
                        throw e
                    }
                    SppTransport(socket, ioDispatcher)
                }
            }
        }

    private companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }
}

private fun closeQuietly(socket: BluetoothSocket) {
    try {
        socket.close()
    } catch (_: IOException) {
        // Already broken; nothing left to release.
    }
}

/**
 * Bluetooth Classic serial link. A reader coroutine copies the socket's blocking input into a channel, so
 * [read] can be cancelled by the session's timeouts (a blocking stream read cannot).
 */
private class SppTransport(
    private val socket: BluetoothSocket,
    private val ioDispatcher: CoroutineDispatcher,
) : ObdTransport {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val incoming = Channel<ByteArray>(Channel.UNLIMITED)

    init {
        scope.launch {
            val buffer = ByteArray(READ_BUFFER_SIZE)
            try {
                val input = socket.inputStream
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (count > 0) incoming.send(buffer.copyOf(count))
                }
                incoming.close(TransportClosedException())
            } catch (e: IOException) {
                incoming.close(TransportClosedException(e.message ?: "Bluetooth link closed"))
            }
        }
    }

    override suspend fun write(data: ByteArray) {
        try {
            withContext(ioDispatcher) {
                socket.outputStream.write(data)
                socket.outputStream.flush()
            }
        } catch (e: IOException) {
            throw TransportClosedException(e.message ?: "Bluetooth write failed")
        }
    }

    override suspend fun read(): ByteArray = incoming.receive()

    override suspend fun close() {
        withContext(ioDispatcher) { closeQuietly(socket) }
        scope.cancel()
    }

    companion object {
        const val READ_BUFFER_SIZE = 256
    }
}
