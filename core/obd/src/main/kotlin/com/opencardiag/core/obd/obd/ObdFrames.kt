package com.opencardiag.core.obd.obd

/**
 * Turns cleaned ELM327 answer lines (headers off) into one byte payload per responding ECU.
 *
 * Handles:
 * - single-frame answers, one line per ECU: `41 0C 1A F8`
 * - CAN ISO-TP multi-frame answers: `014` / `0: 49 02 01 31 44 34` / `1: ...`
 * - answers with or without spaces (`ATS0`).
 */
object ObdFrames {
    private val multiFrameLine = Regex("^([0-9A-F]):\\s*(.*)$")
    private val lengthLine = Regex("^[0-9A-F]{3}$")

    fun payloads(lines: List<String>): List<ByteArray> {
        val normalized = lines.map { it.trim().uppercase() }.filter { it.isNotEmpty() }
        val isMultiFrame = normalized.any { multiFrameLine.matches(it) }
        if (!isMultiFrame) return normalized.mapNotNull { hexToBytes(it) }

        val declaredLength = normalized.firstOrNull { lengthLine.matches(it) }?.toInt(radix = 16)
        val segments =
            normalized.mapNotNull { line ->
                val match = multiFrameLine.matchEntire(line) ?: return@mapNotNull null
                val index = match.groupValues[1].toInt(radix = 16)
                val bytes = hexToBytes(match.groupValues[2]) ?: return@mapNotNull null
                index to bytes
            }
        // Indexes wrap 0..F; keep received order, which the adapter preserves.
        val joined = segments.flatMap { it.second.asList() }.toByteArray()
        val payload =
            if (declaredLength != null &&
                declaredLength <= joined.size
            ) {
                joined.copyOf(declaredLength)
            } else {
                joined
            }
        return listOf(payload)
    }

    /** Returns null for anything that is not an even number of hex digits. */
    fun hexToBytes(text: String): ByteArray? {
        val compact = text.filterNot { it.isWhitespace() }
        if (compact.isEmpty() || compact.length % 2 != 0) return null
        if (!compact.all { it in '0'..'9' || it in 'A'..'F' || it in 'a'..'f' }) return null
        return ByteArray(compact.length / 2) { i -> compact.substring(i * 2, i * 2 + 2).toInt(HEX_RADIX).toByte() }
    }

    private const val HEX_RADIX = 16
}

private const val BYTE_MASK = 0xFF

/** Unsigned value of a byte (Kotlin bytes are signed). */
internal fun Byte.u(): Int = toInt() and BYTE_MASK

/**
 * Locale-independent formatting. Plain `String.format` uses the device locale, which writes Persian digits on a
 * Persian-language phone and would corrupt commands such as `010C`.
 */
internal fun fmt(
    pattern: String,
    vararg args: Any,
): String = String.format(java.util.Locale.ROOT, pattern, *args)
