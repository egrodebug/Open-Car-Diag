package com.opencardiag.core.obd.elm

/** ELM327 `ATSP n` protocol numbers. */
enum class ElmProtocol(val code: Char, val isCan: Boolean, val displayName: String) {
    AUTO('0', isCan = false, "Automatic"),
    SAE_J1850_PWM('1', isCan = false, "SAE J1850 PWM"),
    SAE_J1850_VPW('2', isCan = false, "SAE J1850 VPW"),
    ISO_9141_2('3', isCan = false, "ISO 9141-2 (5 baud init)"),
    ISO_14230_4_KWP_5BAUD('4', isCan = false, "ISO 14230-4 KWP (5 baud init)"),
    ISO_14230_4_KWP_FAST('5', isCan = false, "ISO 14230-4 KWP (fast init)"),
    ISO_15765_4_CAN_11BIT_500K('6', isCan = true, "ISO 15765-4 CAN (11 bit, 500 kbaud)"),
    ISO_15765_4_CAN_29BIT_500K('7', isCan = true, "ISO 15765-4 CAN (29 bit, 500 kbaud)"),
    ISO_15765_4_CAN_11BIT_250K('8', isCan = true, "ISO 15765-4 CAN (11 bit, 250 kbaud)"),
    ISO_15765_4_CAN_29BIT_250K('9', isCan = true, "ISO 15765-4 CAN (29 bit, 250 kbaud)"),
    ;

    val setCommand: String get() = "ATSP$code"

    companion object {
        /** Parses the answer of `ATDPN`, e.g. `A6` (auto, found 6) or `5`. */
        fun fromDpn(answer: String): ElmProtocol? {
            val code =
                answer
                    .trim()
                    .uppercase()
                    .removePrefix("A")
                    .firstOrNull() ?: return null
            return entries.firstOrNull { it.code == code }
        }
    }
}
