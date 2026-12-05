package com.opencardiag.core.obd.obd

data class PidValue(val definition: PidDefinition, val value: Double)

data class MonitorStatus(val milOn: Boolean, val dtcCount: Int)

/** Decoders for standard OBD-II answers. All functions take the payloads from [ObdFrames.payloads]. */
object ObdDecoder {
    private const val MODE_01_RESPONSE = 0x41
    private const val MODE_09_RESPONSE = 0x49

    /** Decodes a mode 01 answer for [definition]. Uses the first ECU that answered with enough bytes. */
    fun decodePid(
        definition: PidDefinition,
        payloads: List<ByteArray>,
    ): PidValue? {
        val data = mode01Data(definition.pid, definition.dataBytes, payloads) ?: return null
        return PidValue(definition, definition.formula(data))
    }

    /**
     * Decodes a "supported PIDs" bitmap answer (`0100`, `0120`, `0140`, ...). Bit 7 of the first byte means
     * PID base+1. Answers of several ECUs are merged.
     */
    fun decodeSupportedPids(
        basePid: Int,
        payloads: List<ByteArray>,
    ): Set<Int> {
        val result = sortedSetOf<Int>()
        for (payload in payloads) {
            val data = dataAfterHeader(payload, basePid, 4) ?: continue
            for (byteIndex in 0 until 4) {
                for (bit in 0 until 8) {
                    if (data[byteIndex] and (0x80 shr bit) != 0) result += basePid + byteIndex * 8 + bit + 1
                }
            }
        }
        return result
    }

    /** Mode 01 PID 01: MIL lamp and number of stored confirmed DTCs. */
    fun decodeMonitorStatus(payloads: List<ByteArray>): MonitorStatus? {
        val data = mode01Data(0x01, 4, payloads) ?: return null
        return MonitorStatus(milOn = data[0] and 0x80 != 0, dtcCount = data[0] and 0x7F)
    }

    /**
     * Mode 09 PID 02 (VIN). Supports CAN (`49 02 01` + 17 ASCII bytes, after ISO-TP reassembly) and K-Line
     * (five lines `49 02 <seq> b1 b2 b3 b4`).
     */
    fun decodeVin(payloads: List<ByteArray>): String? {
        val vinPayloads = payloads.filter { it.size >= 3 && it[0].u() == MODE_09_RESPONSE && it[1].u() == 0x02 }
        if (vinPayloads.isEmpty()) return null
        val bytes =
            if (vinPayloads.size == 1) {
                vinPayloads.single().drop(3)
            } else {
                vinPayloads.sortedBy { it[2].u() }.flatMap { it.drop(3) }
            }
        val text =
            bytes
                .map { it.u() }
                .filter { it in 0x21..0x7E }
                .map { it.toChar() }
                .joinToString("")
        return text.takeIf { it.length == 17 }
    }

    private fun mode01Data(
        pid: Int,
        size: Int,
        payloads: List<ByteArray>,
    ): IntArray? = payloads.firstNotNullOfOrNull { dataAfterHeader(it, pid, size) }

    private fun dataAfterHeader(
        payload: ByteArray,
        pid: Int,
        size: Int,
    ): IntArray? {
        if (payload.size < 2 + size) return null
        if (payload[0].u() != MODE_01_RESPONSE || payload[1].u() != pid) return null
        return IntArray(size) { payload[2 + it].u() }
    }
}
