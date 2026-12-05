package com.opencardiag.core.obd.transport

import com.opencardiag.core.obd.obd.fmt

/**
 * A simulated ELM327 + engine ECU for demo mode and tests: a K-Line (KWP2000) car with two stored codes, similar
 * to the older Iranian ECUs. Values change slightly on every request so live screens visibly update.
 */
class DemoVehicle {
    private var tick = 0
    private var codesCleared = false

    fun respond(command: String): String {
        val cmd = command.uppercase().replace(" ", "")
        return when {
            cmd == "ATZ" -> "ELM327 v1.5"
            cmd == "ATDPN" -> "A5"
            cmd.startsWith("AT") -> "OK"
            cmd == "0100" -> "41 00 BE 3E B8 11"
            cmd == "0120" -> "41 20 80 00 00 01"
            cmd == "0140" -> "41 40 40 00 00 00"
            cmd == "0101" -> if (codesCleared) "41 01 00 07 E5 00" else "41 01 82 07 E5 00"
            cmd == "0104" -> hex(0x04, 60 + wobble(10))
            cmd == "0105" -> hex(0x05, 40 + 88 + wobble(2))
            cmd == "010B" -> hex(0x0B, 35 + wobble(5))
            cmd == "010C" -> rpm(820 + wobble(60))
            cmd == "010D" -> hex(0x0D, 0)
            cmd == "010E" -> hex(0x0E, 128 + 20 + wobble(4))
            cmd == "010F" -> hex(0x0F, 40 + 32 + wobble(1))
            cmd == "0111" -> hex(0x11, 4)
            cmd == "0142" -> fmt("41 42 37 %02X", 0x6E + wobble(10))
            cmd == "0902" -> DEMO_VIN_LINES.joinToString("\r")
            cmd == "03" -> if (codesCleared) "43 00 00 00 00 00 00" else "43 01 33 03 01 00 00"
            cmd == "07" -> "43 00 00 00 00 00 00".replaceFirst("43", "47")
            cmd == "04" -> "44".also { codesCleared = true }
            else -> "NO DATA"
        }.also { tick++ }
    }

    private fun wobble(range: Int): Int = if (range == 0) 0 else (tick * 7919 % (range * 2 + 1)) - range

    private fun hex(
        pid: Int,
        value: Int,
    ): String = fmt("41 %02X %02X", pid, value.coerceIn(0, 255))

    private fun rpm(value: Int): String {
        val raw = value * 4
        return fmt("41 0C %02X %02X", raw shr 8, raw and 0xFF)
    }

    fun transport(chunkSize: Int = 8): ScriptedTransport = ScriptedTransport(chunkSize) { respond(it) }

    private companion object {
        /** K-Line style VIN answer for the obviously fake VIN `NAA99999999999999`. */
        val DEMO_VIN_LINES =
            listOf(
                "49 02 01 00 00 00 4E",
                "49 02 02 41 41 39 39",
                "49 02 03 39 39 39 39",
                "49 02 04 39 39 39 39",
                "49 02 05 39 39 39 39",
            )
    }
}
