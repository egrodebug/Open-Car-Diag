package com.opencardiag.data

import com.opencardiag.core.obd.transport.ObdTransport
import com.opencardiag.core.obd.transport.TransportClosedException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * A serial link over blocking streams (Bluetooth RFCOMM or a TCP socket). A reader coroutine copies the input into a
 * channel, so [read] can be cancelled by the session's timeouts (a blocking stream read cannot).
 */
internal class StreamTransport(
    private val input: InputStream,
    private val output: OutputStream,
    private val link: Closeable,
    private val ioDispatcher: CoroutineDispatcher,
    private val name: String,
) : ObdTransport {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val incoming = Channel<ByteArray>(Channel.UNLIMITED)

    init {
        scope.launch {
            val buffer = ByteArray(READ_BUFFER_SIZE)
            try {
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (count > 0) incoming.send(buffer.copyOf(count))
                }
                incoming.close(TransportClosedException())
            } catch (e: IOException) {
                incoming.close(TransportClosedException(e.message ?: "$name link closed"))
            }
        }
    }

    override suspend fun write(data: ByteArray) {
        try {
            withContext(ioDispatcher) {
                output.write(data)
                output.flush()
            }
        } catch (e: IOException) {
            throw TransportClosedException(e.message ?: "$name write failed")
        }
    }

    override suspend fun read(): ByteArray = incoming.receive()

    override suspend fun close() {
        withContext(ioDispatcher) { closeQuietly(link) }
        scope.cancel()
    }

    private companion object {
        const val READ_BUFFER_SIZE = 256
    }
}

internal fun closeQuietly(link: Closeable) {
    try {
        link.close()
    } catch (_: IOException) {
        // Already broken; nothing left to release.
    }
}
