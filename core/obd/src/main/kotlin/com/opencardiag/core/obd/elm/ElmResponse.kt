package com.opencardiag.core.obd.elm

/** Result of one command sent to an ELM327-compatible adapter. */
sealed interface ElmResponse {
    /** Adapter answered with content lines (already cleaned of echo, `SEARCHING...` and bus-init notices). */
    data class Ok(val lines: List<String>) : ElmResponse

    /** `NO DATA`: the vehicle did not answer this request (often: PID not supported). */
    data object NoData : ElmResponse

    /** `?`: the adapter did not understand the command (common on clones for less used AT commands). */
    data object UnknownCommand : ElmResponse

    data class Error(val kind: ElmErrorKind, val raw: String) : ElmResponse

    /** No `>` prompt arrived within the timeout. */
    data object Timeout : ElmResponse
}

enum class ElmErrorKind {
    UNABLE_TO_CONNECT,
    BUS_INIT_ERROR,
    CAN_ERROR,
    BUS_BUSY,
    BUS_ERROR,
    DATA_ERROR,
    BUFFER_FULL,
    FB_ERROR,
    RX_ERROR,
    STOPPED,
    LOW_VOLTAGE_RESET,
}

/** Pure parser for the text the adapter sends before its `>` prompt. */
object ElmResponseParser {
    private const val SEARCHING = "SEARCHING..."
    private const val NO_DATA = "NO DATA"
    private const val BUS_INIT_PREFIX = "BUS INIT:"

    private val errorPrefixes: List<Pair<String, ElmErrorKind>> =
        listOf(
            "UNABLE TO CONNECT" to ElmErrorKind.UNABLE_TO_CONNECT,
            "CAN ERROR" to ElmErrorKind.CAN_ERROR,
            "BUS BUSY" to ElmErrorKind.BUS_BUSY,
            "BUS ERROR" to ElmErrorKind.BUS_ERROR,
            "DATA ERROR" to ElmErrorKind.DATA_ERROR,
            "<DATA ERROR" to ElmErrorKind.DATA_ERROR,
            "BUFFER FULL" to ElmErrorKind.BUFFER_FULL,
            "FB ERROR" to ElmErrorKind.FB_ERROR,
            "<RX ERROR" to ElmErrorKind.RX_ERROR,
            "RX ERROR" to ElmErrorKind.RX_ERROR,
            "STOPPED" to ElmErrorKind.STOPPED,
            "LV RESET" to ElmErrorKind.LOW_VOLTAGE_RESET,
            "ERR" to ElmErrorKind.BUS_ERROR,
        )

    /**
     * @param raw everything received before the `>` prompt (prompt itself may be included or not).
     * @param command the command that was sent, used to drop the echo line when echo is still on.
     */
    fun parse(
        raw: String,
        command: String? = null,
    ): ElmResponse {
        val echo = command?.trim()?.uppercase()?.replace(" ", "")
        val lines =
            raw
                .replace(">", "")
                .split('\r', '\n')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { it.uppercase() }

        val content = mutableListOf<String>()
        for (line in lines) {
            val isEcho = echo != null && line.replace(" ", "") == echo
            if (isEcho || line == SEARCHING) continue
            when {
                line.startsWith(BUS_INIT_PREFIX) -> {
                    if (line.endsWith("ERROR")) return ElmResponse.Error(ElmErrorKind.BUS_INIT_ERROR, line)
                    // "BUS INIT: ...OK" may be followed by data on the same line on some clones.
                    val rest = line.substringAfter("OK", missingDelimiterValue = "").trim()
                    if (rest.isNotEmpty()) content += rest
                }

                else -> {
                    content += line.removePrefix(SEARCHING).trim()
                }
            }
        }

        return classify(content.filter { it.isNotEmpty() })
    }

    private fun classify(lines: List<String>): ElmResponse {
        val error =
            lines.firstNotNullOfOrNull { line ->
                errorPrefixes
                    .firstOrNull { (prefix, _) ->
                        line.startsWith(prefix)
                    }?.let { ElmResponse.Error(it.second, line) }
            }
        return when {
            lines.isEmpty() || lines.all { it == NO_DATA } -> ElmResponse.NoData

            lines.all { it == "?" } -> ElmResponse.UnknownCommand

            error != null -> error

            // Some adapters report NO DATA from one ECU while another ECU answers; keep only real data.
            else -> ElmResponse.Ok(lines.filter { it != NO_DATA })
        }
    }
}
