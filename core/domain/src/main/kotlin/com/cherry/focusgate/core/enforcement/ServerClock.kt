package com.cherry.focusgate.core.enforcement

/** A server instant anchored to monotonic uptime in one specific device boot. */
data class ServerClock(
    val serverEpochSeconds: Long,
    val savedElapsedMillis: Long,
    val savedBootCount: Int
) {
    fun nowEpochSeconds(elapsedMillis: Long, bootCount: Int): Long {
        if (!valid(elapsedMillis, bootCount)) return 0L
        return serverEpochSeconds + (elapsedMillis - savedElapsedMillis) / 1000L
    }

    fun freshness(elapsedMillis: Long, bootCount: Int, maxAgeMillis: Long): GateStateFreshness {
        if (!valid(elapsedMillis, bootCount)) return GateStateFreshness.MISSING
        return if (maxAgeMillis > 0 && elapsedMillis - savedElapsedMillis <= maxAgeMillis) {
            GateStateFreshness.FRESH
        } else GateStateFreshness.STALE
    }

    private fun valid(elapsedMillis: Long, bootCount: Int): Boolean =
        serverEpochSeconds > 0L && savedElapsedMillis >= 0L &&
            savedBootCount >= 0 && bootCount == savedBootCount && elapsedMillis >= savedElapsedMillis
}
