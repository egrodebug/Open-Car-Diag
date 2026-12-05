package com.opencardiag.core.obd.transport

/**
 * Raw byte link to an OBD adapter (Bluetooth SPP, BLE, Wi-Fi, or a fake).
 *
 * Implementations must be safe to call from a single coroutine at a time; [com.opencardiag.core.obd.elm.ElmSession]
 * serializes access. [read] suspends until at least one byte is available and never returns an empty array
 * unless the link is closed, in which case it throws [TransportClosedException].
 */
interface ObdTransport {
    suspend fun write(data: ByteArray)

    suspend fun read(): ByteArray

    suspend fun close()
}

class TransportClosedException(message: String = "Transport closed") : Exception(message)
