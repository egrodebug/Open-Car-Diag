package com.opencardiag.core.obd.elm

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ElmResponseParserTest {
    private data class Case(val raw: String, val command: String?, val expected: ElmResponse)

    private val cases =
        listOf(
            Case("41 0C 1A F8\r\r>", "010C", ElmResponse.Ok(listOf("41 0C 1A F8"))),
            Case("410C1AF8\r>", "010C", ElmResponse.Ok(listOf("410C1AF8"))),
            Case("010C\r41 0C 1A F8\r\r>", "010C", ElmResponse.Ok(listOf("41 0C 1A F8"))),
            Case("SEARCHING...\r41 00 BE 3E B8 11\r\r>", "0100", ElmResponse.Ok(listOf("41 00 BE 3E B8 11"))),
            Case("BUS INIT: ...OK\r41 00 BE 3E B8 11\r>", "0100", ElmResponse.Ok(listOf("41 00 BE 3E B8 11"))),
            Case("BUS INIT: ...ERROR\r>", "0100", ElmResponse.Error(ElmErrorKind.BUS_INIT_ERROR, "BUS INIT: ...ERROR")),
            Case("NO DATA\r\r>", "0151", ElmResponse.NoData),
            Case("SEARCHING...\rNO DATA\r>", "0100", ElmResponse.NoData),
            Case("?\r>", "ATBRD10", ElmResponse.UnknownCommand),
            Case(
                "SEARCHING...\rUNABLE TO CONNECT\r>",
                "0100",
                ElmResponse.Error(ElmErrorKind.UNABLE_TO_CONNECT, "UNABLE TO CONNECT"),
            ),
            Case("CAN ERROR\r>", "0100", ElmResponse.Error(ElmErrorKind.CAN_ERROR, "CAN ERROR")),
            Case("STOPPED\r>", "0100", ElmResponse.Error(ElmErrorKind.STOPPED, "STOPPED")),
            Case("BUFFER FULL\r>", "0100", ElmResponse.Error(ElmErrorKind.BUFFER_FULL, "BUFFER FULL")),
            Case("ERR94\r>", "0100", ElmResponse.Error(ElmErrorKind.BUS_ERROR, "ERR94")),
            Case("OK\r>", "ATE0", ElmResponse.Ok(listOf("OK"))),
            Case("\r\rELM327 v1.5\r\r>", "ATZ", ElmResponse.Ok(listOf("ELM327 V1.5"))),
            Case("41 0C 1A F8\rNO DATA\r>", "010C", ElmResponse.Ok(listOf("41 0C 1A F8"))),
            Case("\r>", "0100", ElmResponse.NoData),
            Case(
                "014\r0: 49 02 01 31 44 34\r1: 47 50 30 30 52 35 35\r2: 42 31 32 33 34 35 36\r>",
                "0902",
                ElmResponse.Ok(
                    listOf("014", "0: 49 02 01 31 44 34", "1: 47 50 30 30 52 35 35", "2: 42 31 32 33 34 35 36"),
                ),
            ),
        )

    @Test
    fun `parses every captured answer form`() {
        for (case in cases) {
            assertThat(ElmResponseParser.parse(case.raw, case.command)).isEqualTo(case.expected)
        }
    }

    @Test
    fun `protocol from ATDPN`() {
        assertThat(ElmProtocol.fromDpn("A6")).isEqualTo(ElmProtocol.ISO_15765_4_CAN_11BIT_500K)
        assertThat(ElmProtocol.fromDpn("5")).isEqualTo(ElmProtocol.ISO_14230_4_KWP_FAST)
        assertThat(ElmProtocol.fromDpn("A3")).isEqualTo(ElmProtocol.ISO_9141_2)
        assertThat(ElmProtocol.fromDpn("")).isNull()
        assertThat(ElmProtocol.fromDpn("Z")).isNull()
    }
}
