package com.opencardiag.core.obd.obd

data class PidValue(val definition: PidDefinition, val value: Double)

data class MonitorStatus(val milOn: Boolean, val dtcCount: Int)

/**
 * Engine values the ECU stored when it set [cause] (mode 02, frame 0). [cause] is null when the ECU stored a frame
 * without saying which code triggered it.
 */
data class FreezeFrame(val cause: DtcCode?, val values: List<PidValue>)

/** Decoders for standard OBD-II answers. All functions take the payloads from [ObdFrames.payloads]. */
object ObdDecoder {
    private const val MODE_01_RESPONSE = 0x41
    private const val MODE_02_RESPONSE = 0x42
    private const val MODE_09_RESPONSE = 0x49
    private const val BITMAP_BYTES = 4

    /** Mode 02 PID 02: the trouble code that caused the freeze frame. */
    const val FREEZE_FRAME_DTC_PID = 0x02

    /** Decodes a mode 01 answer for [definition]. Uses the first ECU that answered with enough bytes. */
    fun decodePid(
        definition: PidDefinition,
        payloads: List<ByteArray>,
    ): PidValue? {
        val data =
            firstData(payloads, intArrayOf(MODE_01_RESPONSE, definition.pid), definition.dataBytes) ?: return null
        return PidValue(definition, definition.formula(data))
    }

    /**
     * Decodes a mode 02 answer (`42 <pid> <frame> data…`) for [definition]. Same formulas as mode 01; only the
     * header differs.
     */
    fun decodeFreezeFramePid(
        definition: PidDefinition,
        payloads: List<ByteArray>,
        frame: Int = 0,
    ): PidValue? {
        val header = intArrayOf(MODE_02_RESPONSE, definition.pid, frame)
        val data = firstData(payloads, header, definition.dataBytes) ?: return null
        return PidValue(definition, definition.formula(data))
    }

    /**
     * Mode 02 PID 02. Null when no ECU answered with this frame, or when it answered `00 00` (no freeze frame stored).
     */
    fun decodeFreezeFrameDtc(
        payloads: List<ByteArray>,
        frame: Int = 0,
    ): DtcCode? {
        val data = firstData(payloads, intArrayOf(MODE_02_RESPONSE, FREEZE_FRAME_DTC_PID, frame), 2) ?: return null
        return DtcDecoder.decode(data[0], data[1])
    }

    /**
     * Decodes a "supported PIDs" bitmap answer (`0100`, `0120`, `0140`, ...). Bit 7 of the first byte means
     * PID base+1. Answers of several ECUs are merged.
     */
    fun decodeSupportedPids(
        basePid: Int,
        payloads: List<ByteArray>,
    ): Set<Int> = supportedFromBitmaps(basePid, payloads, intArrayOf(MODE_01_RESPONSE, basePid))

    /** The freeze-frame version of [decodeSupportedPids]: `02 00 00` → `42 00 00 <bitmap>`. */
    fun decodeFreezeFrameSupportedPids(
        basePid: Int,
        payloads: List<ByteArray>,
        frame: Int = 0,
    ): Set<Int> = supportedFromBitmaps(basePid, payloads, intArrayOf(MODE_02_RESPONSE, basePid, frame))

    /** Mode 01 PID 01: MIL lamp and number of stored confirmed DTCs. */
    fun decodeMonitorStatus(payloads: List<ByteArray>): MonitorStatus? {
        val data = firstData(payloads, intArrayOf(MODE_01_RESPONSE, 0x01), 4) ?: return null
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

    private fun supportedFromBitmaps(
        basePid: Int,
        payloads: List<ByteArray>,
        header: IntArray,
    ): Set<Int> {
        val result = sortedSetOf<Int>()
        for (payload in payloads) {
            val data = dataAfter(payload, header, BITMAP_BYTES) ?: continue
            for (byteIndex in 0 until BITMAP_BYTES) {
                for (bit in 0 until 8) {
                    if (data[byteIndex] and (0x80 shr bit) != 0) result += basePid + byteIndex * 8 + bit + 1
                }
            }
        }
        return result
    }

    /** The data of the first ECU whose answer starts with [header] and has at least [size] data bytes. */
    private fun firstData(
        payloads: List<ByteArray>,
        header: IntArray,
        size: Int,
    ): IntArray? = payloads.firstNotNullOfOrNull { dataAfter(it, header, size) }

    private fun dataAfter(
        payload: ByteArray,
        header: IntArray,
        size: Int,
    ): IntArray? {
        if (payload.size < header.size + size) return null
        if (header.indices.any { payload[it].u() != header[it] }) return null
        return IntArray(size) { payload[header.size + it].u() }
    }
}
