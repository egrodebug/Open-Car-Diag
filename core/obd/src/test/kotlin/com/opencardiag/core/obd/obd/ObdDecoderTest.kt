package com.opencardiag.core.obd.obd

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ObdDecoderTest {
    private fun payloads(vararg lines: String) = ObdFrames.payloads(lines.toList())

    private data class PidCase(val definition: PidDefinition, val line: String, val expected: Double)

    @Test
    fun `pid formulas`() {
        val cases =
            listOf(
                PidCase(Pids.ENGINE_RPM, "41 0C 1A F8", 1726.0),
                PidCase(Pids.ENGINE_RPM, "410C0000", 0.0),
                PidCase(Pids.ENGINE_RPM, "41 0C FF FF", 16383.75),
                PidCase(Pids.VEHICLE_SPEED, "41 0D 3C", 60.0),
                PidCase(Pids.COOLANT_TEMP, "41 05 7B", 83.0),
                PidCase(Pids.COOLANT_TEMP, "41 05 00", -40.0),
                PidCase(Pids.INTAKE_AIR_TEMP, "41 0F 48", 32.0),
                PidCase(Pids.ENGINE_LOAD, "41 04 FF", 100.0),
                PidCase(Pids.THROTTLE, "41 11 00", 0.0),
                PidCase(Pids.SHORT_FUEL_TRIM_1, "41 06 80", 0.0),
                PidCase(Pids.SHORT_FUEL_TRIM_1, "41 06 00", -100.0),
                PidCase(Pids.LONG_FUEL_TRIM_1, "41 07 90", 12.5),
                PidCase(Pids.TIMING_ADVANCE, "41 0E 94", 10.0),
                PidCase(Pids.INTAKE_MAP, "41 0B 23", 35.0),
                PidCase(Pids.MAF, "41 10 01 F4", 5.0),
                PidCase(Pids.MODULE_VOLTAGE, "41 42 37 6E", 14.19),
                PidCase(Pids.FUEL_LEVEL, "41 2F 80", 128 * 100.0 / 255),
                PidCase(Pids.RUN_TIME, "41 1F 01 00", 256.0),
                PidCase(Pids.OIL_TEMP, "41 5C 82", 90.0),
            )
        for (case in cases) {
            val value = ObdDecoder.decodePid(case.definition, payloads(case.line))
            assertThat(value).isNotNull()
            assertThat(value!!.value).isWithin(1e-9).of(case.expected)
        }
    }

    @Test
    fun `pid decoding rejects wrong pid, short and malformed answers`() {
        assertThat(ObdDecoder.decodePid(Pids.ENGINE_RPM, payloads("41 0D 3C"))).isNull()
        assertThat(ObdDecoder.decodePid(Pids.ENGINE_RPM, payloads("41 0C 1A"))).isNull()
        assertThat(ObdDecoder.decodePid(Pids.ENGINE_RPM, payloads("41 0C 1A F"))).isNull()
        assertThat(ObdDecoder.decodePid(Pids.ENGINE_RPM, payloads("7F 01 12"))).isNull()
        assertThat(ObdDecoder.decodePid(Pids.ENGINE_RPM, payloads("SEARCHING"))).isNull()
        assertThat(ObdDecoder.decodePid(Pids.ENGINE_RPM, emptyList())).isNull()
    }

    @Test
    fun `pid decoding uses the first ECU that answers`() {
        val value = ObdDecoder.decodePid(Pids.VEHICLE_SPEED, payloads("41 0D 3C", "41 0D 3D"))
        assertThat(value!!.value).isEqualTo(60.0)
    }

    @Test
    fun `supported pids bitmap`() {
        val pids = ObdDecoder.decodeSupportedPids(0x00, payloads("41 00 BE 3E B8 11"))
        assertThat(pids)
            .containsExactly(
                0x01,
                0x03,
                0x04,
                0x05,
                0x06,
                0x07,
                0x0B,
                0x0C,
                0x0D,
                0x0E,
                0x0F,
                0x11,
                0x13,
                0x14,
                0x15,
                0x1C,
                0x20,
            ).inOrder()
        assertThat(ObdDecoder.decodeSupportedPids(0x20, payloads("41 20 80 00 00 01"))).containsExactly(0x21, 0x40)
    }

    @Test
    fun `supported pids are merged across ECUs`() {
        val pids = ObdDecoder.decodeSupportedPids(0x00, payloads("41 00 80 00 00 00", "41 00 00 00 00 01"))
        assertThat(pids).containsExactly(0x01, 0x20)
    }

    @Test
    fun `monitor status`() {
        assertThat(ObdDecoder.decodeMonitorStatus(payloads("41 01 82 07 E5 00"))).isEqualTo(MonitorStatus(true, 2))
        assertThat(ObdDecoder.decodeMonitorStatus(payloads("41 01 00 07 E5 00"))).isEqualTo(MonitorStatus(false, 0))
    }

    @Test
    fun `vin over CAN multi frame`() {
        val lines =
            listOf("014", "0: 49 02 01 31 44 34", "1: 47 50 30 30 52 35 35", "2: 42 31 32 33 34 35 36")
        assertThat(ObdDecoder.decodeVin(ObdFrames.payloads(lines))).isEqualTo("1D4GP00R55B123456")
    }

    @Test
    fun `vin over K-Line five lines in any order`() {
        val vin =
            ObdDecoder.decodeVin(
                payloads(
                    "49 02 02 41 41 39 39",
                    "49 02 01 00 00 00 4E",
                    "49 02 03 39 39 39 39",
                    "49 02 05 39 39 39 39",
                    "49 02 04 39 39 39 39",
                ),
            )
        assertThat(vin).isEqualTo("NAA99999999999999")
    }

    @Test
    fun `incomplete vin is rejected`() {
        assertThat(ObdDecoder.decodeVin(payloads("49 02 01 00 00 00 4E"))).isNull()
    }

    @Test
    fun `iso-tp payload is truncated to declared length`() {
        val payload = ObdFrames.payloads(listOf("008", "0: 43 03 01 33 03 01", "1: 01 71 00 00 00 00 00"))
        assertThat(payload.single().map { it.toInt() and 0xFF })
            .containsExactly(0x43, 0x03, 0x01, 0x33, 0x03, 0x01, 0x01, 0x71)
            .inOrder()
    }
}
