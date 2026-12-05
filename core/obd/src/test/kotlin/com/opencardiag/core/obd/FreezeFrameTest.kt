package com.opencardiag.core.obd

import com.google.common.truth.Truth.assertThat
import com.opencardiag.core.obd.elm.ElmResponse
import com.opencardiag.core.obd.elm.ElmSession
import com.opencardiag.core.obd.obd.DtcCode
import com.opencardiag.core.obd.obd.ObdDecoder
import com.opencardiag.core.obd.obd.ObdFrames
import com.opencardiag.core.obd.obd.Pids
import com.opencardiag.core.obd.transport.DemoVehicle
import com.opencardiag.core.obd.transport.ScriptedTransport
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

class FreezeFrameTest {
    private fun payloads(vararg lines: String) = ObdFrames.payloads(lines.toList())

    @Test
    fun `mode 02 values decode with the mode 01 formulas`() {
        val cases =
            listOf(
                // One ECU, spaces.
                Triple(Pids.ENGINE_RPM, payloads("42 0C 00 24 B8"), 2350.0),
                // No spaces (ATS0).
                Triple(Pids.COOLANT_TEMP, payloads("42050087"), 95.0),
                // Two ECUs: the first one with the right header wins.
                Triple(Pids.VEHICLE_SPEED, payloads("7F 02 12", "42 0D 00 3E"), 62.0),
            )
        for ((definition, answer, expected) in cases) {
            assertThat(ObdDecoder.decodeFreezeFramePid(definition, answer)?.value).isWithin(0.01).of(expected)
        }
    }

    @Test
    fun `mode 02 answers that do not match are rejected`() {
        val rejected =
            listOf(
                // Wrong frame number.
                payloads("42 0C 01 24 B8"),
                // Too short.
                payloads("42 0C 00 24"),
                // A mode 01 answer is not a freeze frame.
                payloads("41 0C 24 B8"),
                // Another PID.
                payloads("42 0D 00 3E 00"),
            )
        for (answer in rejected) {
            assertThat(ObdDecoder.decodeFreezeFramePid(Pids.ENGINE_RPM, answer)).isNull()
        }
    }

    @Test
    fun `freeze frame cause and support bitmap`() {
        assertThat(ObdDecoder.decodeFreezeFrameDtc(payloads("42 02 00 01 33"))).isEqualTo(DtcCode("P0133"))
        assertThat(ObdDecoder.decodeFreezeFrameDtc(payloads("42 02 00 00 00"))).isNull()
        assertThat(ObdDecoder.decodeFreezeFrameDtc(payloads("43 01 33 00 00"))).isNull()
        assertThat(ObdDecoder.decodeFreezeFrameSupportedPids(0x00, payloads("42 00 00 58 3A 80 00")))
            .containsExactly(0x02, 0x04, 0x05, 0x0B, 0x0C, 0x0D, 0x0F, 0x11)
        // The mode 01 bitmap decoder ignores mode 02 answers and the other way round.
        assertThat(ObdDecoder.decodeSupportedPids(0x00, payloads("42 00 00 58 3A 80 00"))).isEmpty()
    }

    @Test
    fun `demo vehicle freeze frame, erased by clearing codes`() =
        runTest {
            val session = ElmSession(DemoVehicle().transport(chunkSize = 3))
            session.initialize()
            val client = ObdClient(session)

            val frame = (client.readFreezeFrame() as ObdResult.Success).value
            assertThat(frame.cause).isEqualTo(DtcCode("P0133"))
            assertThat(frame.values.associate { it.definition.key to it.value })
                .containsAtLeast("engine_rpm", 2350.0, "vehicle_speed", 62.0, "coolant_temp", 95.0)

            client.clearDtcs()
            assertThat(client.readFreezeFrame()).isEqualTo(ObdResult.NotSupported)
        }

    @Test
    fun `only advertised PIDs are requested`() =
        runTest {
            val transport =
                ScriptedTransport { cmd ->
                    when (cmd) {
                        "020200" -> "42 02 00 03 01"

                        // Advertises only 0x0C.
                        "020000" -> "42 00 00 00 10 00 00"

                        "020C00" -> "42 0C 00 0C 80"

                        else -> "NO DATA"
                    }
                }
            val frame = (ObdClient(ElmSession(transport)).readFreezeFrame() as ObdResult.Success).value

            assertThat(transport.sentCommands).containsExactly("020200", "020000", "020C00").inOrder()
            assertThat(frame.cause).isEqualTo(DtcCode("P0301"))
            assertThat(frame.values.single().value).isEqualTo(800.0)
        }

    @Test
    fun `ECU without mode 02 is reported as not supported, a silent one as failure`() =
        runTest {
            val noMode02 = ScriptedTransport { if (it.startsWith("02")) "?" else "OK" }
            assertThat(ObdClient(ElmSession(noMode02)).readFreezeFrame()).isEqualTo(ObdResult.NotSupported)

            // A timeout on 020200 must not break the next request.
            var silent = true
            val demo = DemoVehicle()
            val flaky = ScriptedTransport { if (silent && it == "020200") null else demo.respond(it) }
            val client =
                ObdClient(ElmSession(flaky, defaultTimeout = 100.milliseconds, resyncTimeout = 100.milliseconds))
            assertThat(client.readFreezeFrame()).isEqualTo(ObdResult.Failure(ElmResponse.Timeout))
            silent = false
            val speed = client.readPid(Pids.VEHICLE_SPEED) as ObdResult.Success
            assertThat(speed.value.value).isEqualTo(0.0)
        }
}
