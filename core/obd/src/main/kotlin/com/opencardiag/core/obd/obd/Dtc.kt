package com.opencardiag.core.obd.obd

/** A diagnostic trouble code such as `P0301`. */
@JvmInline
value class DtcCode(val value: String) {
    val system: DtcSystem get() = DtcSystem.entries.first { it.letter == value[0] }

    /** `true` for manufacturer-specific codes (second character 1 or 3 for P, 1 or 2 for others). */
    val isManufacturerSpecific: Boolean
        get() =
            when (system) {
                DtcSystem.POWERTRAIN -> value[1] == '1' || value[1] == '3'
                else -> value[1] == '1' || value[1] == '2'
            }

    override fun toString(): String = value
}

enum class DtcSystem(val letter: Char) {
    POWERTRAIN('P'),
    CHASSIS('C'),
    BODY('B'),
    NETWORK('U'),
}

enum class DtcKind(val requestCommand: String, val responseMode: Int) {
    STORED("03", 0x43),
    PENDING("07", 0x47),
    PERMANENT("0A", 0x4A),
}

object DtcDecoder {
    private val systemLetters = charArrayOf('P', 'C', 'B', 'U')

    /** Decodes the two raw DTC bytes. Returns null for the `00 00` padding. */
    fun decode(
        high: Int,
        low: Int,
    ): DtcCode? {
        if (high == 0 && low == 0) return null
        val letter = systemLetters[(high shr 6) and 0x03]
        val digit2 = (high shr 4) and 0x03
        val digit3 = high and 0x0F
        return DtcCode(fmt("%c%d%X%02X", letter, digit2, digit3, low))
    }

    /**
     * Decodes a mode 03/07/0A answer.
     *
     * - CAN: `43 <count> <hi> <lo> ...`, multi-frame already reassembled by [ObdFrames].
     * - K-Line / ISO 9141: one or more lines `43 <hi> <lo> <hi> <lo> <hi> <lo>` (three codes per line, padded
     *   with `00 00`).
     *
     * Several ECUs may answer; the codes of all of them are merged without duplicates.
     */
    fun decodeResponse(
        kind: DtcKind,
        payloads: List<ByteArray>,
        isCan: Boolean,
    ): List<DtcCode> {
        val codes = linkedSetOf<DtcCode>()
        for (payload in payloads) {
            if (payload.isEmpty() || payload[0].u() != kind.responseMode) continue
            val start = if (isCan) 2 else 1
            val declared = if (isCan && payload.size >= 2) payload[1].u() else Int.MAX_VALUE
            var index = start
            var taken = 0
            while (index + 1 < payload.size && taken < declared) {
                decode(payload[index].u(), payload[index + 1].u())?.let { codes += it }
                index += 2
                taken++
            }
        }
        return codes.toList()
    }
}
