package com.opencardiag.core.obd.obd

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DtcDecoderTest {
    @Test
    fun `decodes the two dtc bytes`() {
        val cases =
            mapOf(
                (0x01 to 0x33) to "P0133",
                (0x03 to 0x01) to "P0301",
                (0x11 to 0x71) to "P1171",
                (0x3F to 0xFF) to "P3FFF",
                (0x41 to 0x23) to "C0123",
                (0x80 to 0x01) to "B0001",
                (0xC1 to 0x00) to "U0100",
                (0xD2 to 0x34) to "U1234",
            )
        for ((bytes, expected) in cases) {
            assertThat(DtcDecoder.decode(bytes.first, bytes.second)?.value).isEqualTo(expected)
        }
        assertThat(DtcDecoder.decode(0, 0)).isNull()
    }

    @Test
    fun `system and manufacturer flags`() {
        assertThat(DtcCode("P0133").system).isEqualTo(DtcSystem.POWERTRAIN)
        assertThat(DtcCode("P0133").isManufacturerSpecific).isFalse()
        assertThat(DtcCode("P1171").isManufacturerSpecific).isTrue()
        assertThat(DtcCode("U0100").system).isEqualTo(DtcSystem.NETWORK)
        assertThat(DtcCode("B1234").isManufacturerSpecific).isTrue()
    }

    @Test
    fun `k-line answer with padding and several lines`() {
        val codes =
            DtcDecoder.decodeResponse(
                DtcKind.STORED,
                ObdFrames.payloads(listOf("43 01 33 03 01 00 00", "43 11 71 00 00 00 00")),
                isCan = false,
            )
        assertThat(codes.map { it.value }).containsExactly("P0133", "P0301", "P1171").inOrder()
    }

    @Test
    fun `k-line answer without codes`() {
        val codes =
            DtcDecoder.decodeResponse(
                DtcKind.STORED,
                ObdFrames.payloads(listOf("43 00 00 00 00 00 00")),
                isCan = false,
            )
        assertThat(codes).isEmpty()
    }

    @Test
    fun `can single frame with count byte`() {
        val codes =
            DtcDecoder.decodeResponse(
                DtcKind.STORED,
                ObdFrames.payloads(listOf("43 02 01 33 03 01")),
                isCan = true,
            )
        assertThat(codes.map { it.value }).containsExactly("P0133", "P0301").inOrder()
        assertThat(
            DtcDecoder.decodeResponse(DtcKind.STORED, ObdFrames.payloads(listOf("43 00")), isCan = true),
        ).isEmpty()
    }

    @Test
    fun `can multi frame`() {
        val lines = listOf("00A", "0: 43 04 01 33 03 01", "1: 01 71 C1 00 00 00 00")
        val codes = DtcDecoder.decodeResponse(DtcKind.STORED, ObdFrames.payloads(lines), isCan = true)
        assertThat(codes.map { it.value }).containsExactly("P0133", "P0301", "P0171", "U0100").inOrder()
    }

    @Test
    fun `pending and permanent use their own response mode`() {
        val pending =
            DtcDecoder.decodeResponse(
                DtcKind.PENDING,
                ObdFrames.payloads(listOf("47 01 33 00 00 00 00")),
                isCan = false,
            )
        assertThat(pending.map { it.value }).containsExactly("P0133")
        val wrongMode =
            DtcDecoder.decodeResponse(
                DtcKind.PERMANENT,
                ObdFrames.payloads(listOf("43 01 33 00 00 00 00")),
                isCan = false,
            )
        assertThat(wrongMode).isEmpty()
    }

    @Test
    fun `duplicates from several ECUs are merged`() {
        val codes =
            DtcDecoder.decodeResponse(
                DtcKind.STORED,
                ObdFrames.payloads(listOf("43 01 33 00 00 00 00", "43 01 33 00 00 00 00")),
                isCan = false,
            )
        assertThat(codes.map { it.value }).containsExactly("P0133")
    }
}
