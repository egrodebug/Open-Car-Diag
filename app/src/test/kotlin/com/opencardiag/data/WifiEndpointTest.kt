package com.opencardiag.data

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

class WifiEndpointTest {
    @Test
    fun `parses what users type`() {
        val cases =
            listOf(
                Triple("192.168.0.10", "35000", ConnectionSource.Wifi("192.168.0.10", 35000)),
                Triple("  192.168.0.10 ", " 35000 ", ConnectionSource.Wifi("192.168.0.10", 35000)),
                // Persian keyboard digits.
                Triple("۱۹۲.۱۶۸.۰.۱۰", "۳۵۰۰۰", ConnectionSource.Wifi("192.168.0.10", 35000)),
                Triple("10.0.2.2", "35000", ConnectionSource.Wifi("10.0.2.2", 35000)),
                Triple("obd-sim.local", "1", ConnectionSource.Wifi("obd-sim.local", 1)),
                Triple("192.168.0.10", "65535", ConnectionSource.Wifi("192.168.0.10", 65535)),
                Triple("192.168.0.10", "0", null),
                Triple("192.168.0.10", "65536", null),
                Triple("192.168.0.10", "", null),
                Triple("192.168.0.10", "35a", null),
                Triple("192.168.0.256", "35000", null),
                Triple("192.168.0", "35000", null),
                Triple("1.2.3.4.5", "35000", null),
                Triple("", "35000", null),
                Triple("bad host", "35000", null),
                Triple("-adapter", "35000", null),
                Triple("adapter.", "35000", null),
            )
        cases.forEach { (host, port, expected) ->
            assertWithMessage("$host : $port").that(WifiEndpoint.parse(host, port)).isEqualTo(expected)
        }
    }

    @Test
    fun `default endpoint is valid`() {
        assertThat(WifiEndpoint.parse(WifiEndpoint.DEFAULT_HOST, WifiEndpoint.DEFAULT_PORT.toString())).isNotNull()
    }
}
