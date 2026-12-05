package com.opencardiag.core.obd.elm

import com.opencardiag.core.obd.transport.ObdTransport
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Serialized command channel to an ELM327-compatible adapter.
 *
 * The adapter processes one command at a time and ends every answer with a `>` prompt, so each [send] writes one
 * command, then reads until the prompt (or a timeout). Callers on any coroutine may share one session.
 */
class ElmSession(
    private val transport: ObdTransport,
    private val defaultTimeout: Duration = DEFAULT_TIMEOUT,
    private val resyncTimeout: Duration = RESYNC_TIMEOUT,
    private val listener: ElmTrafficListener? = null,
) {
    private val mutex = Mutex()
    private val buffer = StringBuilder()

    /** The command that timed out: its late answer must not be taken for the next one. */
    private var awaitingLateAnswer: String? = null

    suspend fun send(
        command: String,
        timeout: Duration = defaultTimeout,
    ): ElmResponse =
        mutex.withLock {
            awaitingLateAnswer?.let { resync(it) }
            transport.write("$command\r".toByteArray(Charsets.US_ASCII))
            listener?.onTraffic(ElmTraffic.Sent(command))
            val raw = withTimeoutOrNull(timeout) { readUntilPrompt() }
            if (raw == null) {
                awaitingLateAnswer = command
                listener?.onTraffic(ElmTraffic.TimedOut(command, buffer.toString()))
                return@withLock ElmResponse.Timeout
            }
            listener?.onTraffic(ElmTraffic.Received(command, raw))
            ElmResponseParser.parse(raw, command)
        }

    /** Swallows the late answer (up to its prompt); if it never comes, starts from a clean buffer. */
    private suspend fun resync(lateCommand: String) {
        val late = withTimeoutOrNull(resyncTimeout) { readUntilPrompt() }
        if (late != null) {
            listener?.onTraffic(ElmTraffic.LateAnswer(lateCommand, late))
        } else {
            listener?.onTraffic(ElmTraffic.Discarded(lateCommand, buffer.toString()))
            buffer.clear()
        }
        awaitingLateAnswer = null
    }

    private suspend fun readUntilPrompt(): String {
        while (true) {
            val promptIndex = buffer.indexOf(PROMPT)
            if (promptIndex >= 0) {
                val answer = buffer.substring(0, promptIndex)
                buffer.delete(0, promptIndex + 1)
                return answer
            }
            val chunk = transport.read()
            // ELM327 may emit NUL bytes after a reset; they carry no meaning.
            buffer.append(String(chunk, Charsets.US_ASCII).replace("\u0000", ""))
        }
    }

    /**
     * Resets the adapter and applies the settings the parsers in this module expect (echo, linefeeds and headers
     * off, spaces on). Returns the adapter identification (e.g. `ELM327 v1.5`) or null if the reset failed.
     */
    suspend fun initialize(): String? {
        val reset = send("ATZ", timeout = RESET_TIMEOUT)
        val id = (reset as? ElmResponse.Ok)?.lines?.lastOrNull { it.contains("ELM") || it.contains("OBD") }
        if (reset !is ElmResponse.Ok) return null
        for (command in INIT_COMMANDS) {
            // Clones often answer `?` to optional commands; only a timeout means the link is broken.
            if (send(command) == ElmResponse.Timeout) return null
        }
        return id ?: reset.lines.lastOrNull()
    }

    companion object {
        const val PROMPT = '>'
        val DEFAULT_TIMEOUT: Duration = 2.seconds
        val RESET_TIMEOUT: Duration = 3.seconds

        /** The first request after selecting a protocol triggers a bus search, which can take several seconds. */
        val SEARCH_TIMEOUT: Duration = 10.seconds
        val SHORT_TIMEOUT: Duration = 500.milliseconds

        /** How long to wait for the late answer of a timed-out command before sending the next one. */
        val RESYNC_TIMEOUT: Duration = 5.seconds

        val INIT_COMMANDS = listOf("ATE0", "ATL0", "ATS1", "ATH0", "ATAT1")
    }
}
