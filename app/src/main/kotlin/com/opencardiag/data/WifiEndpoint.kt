package com.opencardiag.data

/** Checks what the user typed for a Wi-Fi adapter. Accepts any Unicode digits, so a Persian keyboard works too. */
object WifiEndpoint {
    /** What almost every Wi-Fi ELM327 clone uses out of the box. */
    const val DEFAULT_HOST = "192.168.0.10"
    const val DEFAULT_PORT = 35000

    private const val MAX_PORT = 65535
    private const val MAX_HOST_LENGTH = 253
    private const val MAX_OCTET = 255
    private val ipv4 = Regex("""\d{1,3}(\.\d{1,3}){3}""")
    private val hostname =
        Regex("""[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?(\.[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?)*""")

    /** Null when either part is invalid. */
    fun parse(
        host: String,
        port: String,
    ): ConnectionSource.Wifi? {
        val h = NumberInput.asciiDigits(host.trim())
        val p = NumberInput.parseInt(port)?.takeIf { it in 1..MAX_PORT } ?: return null
        return if (isValidHost(h)) ConnectionSource.Wifi(h, p) else null
    }

    fun isValidHost(host: String): Boolean =
        when {
            host.isEmpty() || host.length > MAX_HOST_LENGTH -> false
            ipv4.matches(host) -> host.split('.').all { it.toInt() <= MAX_OCTET }
            host.all { it.isDigit() || it == '.' } -> false
            else -> hostname.matches(host)
        }
}
