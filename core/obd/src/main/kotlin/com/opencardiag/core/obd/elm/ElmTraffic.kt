package com.opencardiag.core.obd.elm

/** What crossed the adapter link, as raw text. [ElmSession] reports these to an [ElmTrafficListener]. */
sealed interface ElmTraffic {
    val command: String

    /** [command] was written to the adapter. */
    data class Sent(
        override val command: String,
    ) : ElmTraffic

    /** Everything before the prompt, unparsed. */
    data class Received(
        override val command: String,
        val raw: String,
    ) : ElmTraffic

    /** No prompt in time; [partial] is what had arrived so far. */
    data class TimedOut(
        override val command: String,
        val partial: String,
    ) : ElmTraffic

    /** The late answer to a timed-out [command], read and thrown away before the next command. */
    data class LateAnswer(
        override val command: String,
        val raw: String,
    ) : ElmTraffic

    /** The late answer to [command] never completed; [partial] was cleared from the buffer. */
    data class Discarded(
        override val command: String,
        val partial: String,
    ) : ElmTraffic
}

/** Called on the coroutine that sends the command, while the session is locked: keep it quick and non-blocking. */
fun interface ElmTrafficListener {
    fun onTraffic(event: ElmTraffic)
}
