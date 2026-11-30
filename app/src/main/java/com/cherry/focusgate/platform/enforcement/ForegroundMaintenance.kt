package com.cherry.focusgate.platform.enforcement

/** Refresh well before the 12-second freshness limit, without delaying enforcement. */
internal class ForegroundMaintenance(
    private val refreshIfOlderThan: (Long) -> Unit,
    private val enforce: () -> Unit
) {
    fun tick() {
        refreshIfOlderThan(REFRESH_AGE_MS)
        enforce()
    }

    companion object {
        const val INTERVAL_MS = 2_000L
        const val REFRESH_AGE_MS = 4_000L
    }
}
