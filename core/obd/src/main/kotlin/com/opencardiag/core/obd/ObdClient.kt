package com.opencardiag.core.obd

import com.opencardiag.core.obd.elm.ElmProtocol
import com.opencardiag.core.obd.elm.ElmResponse
import com.opencardiag.core.obd.elm.ElmSession
import com.opencardiag.core.obd.obd.DtcCode
import com.opencardiag.core.obd.obd.DtcDecoder
import com.opencardiag.core.obd.obd.DtcKind
import com.opencardiag.core.obd.obd.MonitorStatus
import com.opencardiag.core.obd.obd.ObdDecoder
import com.opencardiag.core.obd.obd.ObdFrames
import com.opencardiag.core.obd.obd.PidDefinition
import com.opencardiag.core.obd.obd.PidValue
import com.opencardiag.core.obd.obd.Pids
import com.opencardiag.core.obd.vehicle.ProtocolAttempt

/** Outcome of an OBD request that may fail in a way the UI should explain. */
sealed interface ObdResult<out T> {
    data class Success<T>(val value: T) : ObdResult<T>

    /** The vehicle answered `NO DATA` or answered without the expected content. */
    data object NotSupported : ObdResult<Nothing>

    data class Failure(val response: ElmResponse) : ObdResult<Nothing>
}

data class EcuLink(val protocol: ElmProtocol, val header: String?, val supportedPids: Set<Int>)

/**
 * Standard OBD-II operations (SAE J1979) on top of an [ElmSession]. Read-only except [clearDtcs].
 */
class ObdClient(private val session: ElmSession) {
    var link: EcuLink? = null
        private set

    /**
     * Tries each attempt in order until the vehicle answers `0100`. Returns the first working link, or null.
     */
    suspend fun connect(attempts: List<ProtocolAttempt>): EcuLink? {
        var customHeaderActive = false
        for (attempt in attempts) {
            // ELM327 has no "reset header only" command; a full re-init restores the default functional header.
            if (customHeaderActive && attempt.header == null) {
                if (session.initialize() == null) return null
                customHeaderActive = false
            }
            if (session.send(attempt.protocol.setCommand) !is ElmResponse.Ok) continue
            if (attempt.header != null) {
                if (session.send("ATSH" + attempt.header.replace(" ", "")) !is ElmResponse.Ok) continue
                customHeaderActive = true
            }
            val answer = session.send("0100", timeout = ElmSession.SEARCH_TIMEOUT)
            if (answer !is ElmResponse.Ok) continue
            val firstPids = ObdDecoder.decodeSupportedPids(0x00, ObdFrames.payloads(answer.lines))
            if (firstPids.isEmpty()) continue

            val protocol =
                if (attempt.protocol == ElmProtocol.AUTO) {
                    (session.send("ATDPN") as? ElmResponse.Ok)?.lines?.firstOrNull()?.let(ElmProtocol::fromDpn)
                        ?: ElmProtocol.AUTO
                } else {
                    attempt.protocol
                }
            val supported = firstPids + readMoreSupportedPids(firstPids)
            return EcuLink(protocol, attempt.header, supported).also { link = it }
        }
        link = null
        return null
    }

    private suspend fun readMoreSupportedPids(first: Set<Int>): Set<Int> {
        val result = mutableSetOf<Int>()
        var base = 0x20
        var hasNext = 0x20 in first
        while (hasNext && base <= 0xC0) {
            val answer = session.send(Pids.supportedPidsCommand(base)) as? ElmResponse.Ok ?: break
            val pids = ObdDecoder.decodeSupportedPids(base, ObdFrames.payloads(answer.lines))
            result += pids
            hasNext = (base + 0x20) in pids
            base += 0x20
        }
        return result
    }

    suspend fun readPid(definition: PidDefinition): ObdResult<PidValue> =
        request(definition.requestCommand) { ObdDecoder.decodePid(definition, it) }

    suspend fun readMonitorStatus(): ObdResult<MonitorStatus> = request("0101") { ObdDecoder.decodeMonitorStatus(it) }

    suspend fun readVin(): ObdResult<String> = request("0902", ElmSession.SEARCH_TIMEOUT) { ObdDecoder.decodeVin(it) }

    suspend fun readDtcs(kind: DtcKind = DtcKind.STORED): ObdResult<List<DtcCode>> {
        val isCan = link?.protocol?.isCan ?: false
        return when (val answer = session.send(kind.requestCommand, ElmSession.SEARCH_TIMEOUT)) {
            // For DTC requests NO DATA means "no codes" on many ECUs.
            ElmResponse.NoData -> {
                ObdResult.Success(emptyList())
            }

            is ElmResponse.Ok -> {
                ObdResult.Success(
                    DtcDecoder.decodeResponse(kind, ObdFrames.payloads(answer.lines), isCan),
                )
            }

            else -> {
                ObdResult.Failure(answer)
            }
        }
    }

    /**
     * Mode 04: clears stored codes, freeze frames and readiness monitors, and turns the MIL off.
     *
     * Destructive. Callers must get explicit user confirmation and should advise doing it with the engine off.
     */
    suspend fun clearDtcs(): ObdResult<Unit> =
        when (val answer = session.send("04", ElmSession.SEARCH_TIMEOUT)) {
            is ElmResponse.Ok -> {
                if (ObdFrames.payloads(answer.lines).any { it.isNotEmpty() && it[0].toInt() == 0x44 }) {
                    ObdResult.Success(Unit)
                } else {
                    ObdResult.Failure(answer)
                }
            }

            ElmResponse.NoData -> {
                ObdResult.NotSupported
            }

            else -> {
                ObdResult.Failure(answer)
            }
        }

    private suspend fun <T> request(
        command: String,
        timeout: kotlin.time.Duration = ElmSession.DEFAULT_TIMEOUT,
        decode: (List<ByteArray>) -> T?,
    ): ObdResult<T> =
        when (val answer = session.send(command, timeout)) {
            is ElmResponse.Ok -> {
                decode(ObdFrames.payloads(answer.lines))?.let { ObdResult.Success(it) }
                    ?: ObdResult.NotSupported
            }

            ElmResponse.NoData -> {
                ObdResult.NotSupported
            }

            else -> {
                ObdResult.Failure(answer)
            }
        }
}
