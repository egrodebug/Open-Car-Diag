package com.opencardiag.core.obd.transport

import kotlinx.coroutines.channels.Channel

/**
 * In-memory adapter for tests and the app's demo mode. Every written command is answered by [respond]; the answer
 * is followed by the `>` prompt, like a real ELM327. Answers may be split into chunks to mimic Bluetooth packets.
 *
 * Return null from [respond] to simulate an adapter that never answers (timeout).
 */
class ScriptedTransport(
    private val chunkSize: Int = Int.MAX_VALUE,
    private val respond: (command: String) -> String?,
) : ObdTransport {
    private val incoming = Channel<ByteArray>(Channel.UNLIMITED)
    private var closed = false

    val sentCommands: MutableList<String> = mutableListOf()

    override suspend fun write(data: ByteArray) {
        if (closed) throw TransportClosedException()
        val command = String(data, Charsets.US_ASCII).trim()
        sentCommands += command
        val answer = respond(command) ?: return
        val bytes = "$answer\r\r>".toByteArray(Charsets.US_ASCII)
        bytes.asList().chunked(chunkSize).forEach { incoming.send(it.toByteArray()) }
    }

    override suspend fun read(): ByteArray {
        if (closed) throw TransportClosedException()
        return incoming.receive()
    }

    override suspend fun close() {
        closed = true
        incoming.close()
    }
}
