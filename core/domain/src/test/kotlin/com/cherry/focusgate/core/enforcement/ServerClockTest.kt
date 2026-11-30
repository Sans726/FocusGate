package com.cherry.focusgate.core.enforcement

import org.junit.Assert.assertEquals
import org.junit.Test

class ServerClockTest {
    private val clock = ServerClock(1_800_000_000L, 60_000L, 7)

    @Test
    fun `time advances only with uptime and freshness expires at twelve seconds`() {
        assertEquals(1_800_000_012L, clock.nowEpochSeconds(72_000L, 7))
        assertEquals(GateStateFreshness.FRESH, clock.freshness(72_000L, 7, 12_000L))
        assertEquals(GateStateFreshness.STALE, clock.freshness(72_001L, 7, 12_000L))
    }

    @Test
    fun `a reboot invalidates the anchor even after uptime catches up`() {
        for (uptime in listOf(1000L, 120_000L)) {
            assertEquals(0L, clock.nowEpochSeconds(uptime, 8))
            assertEquals(GateStateFreshness.MISSING, clock.freshness(uptime, 8, 12_000L))
        }
    }

    @Test
    fun `legacy missing and inconsistent anchors fail closed`() {
        listOf(clock.copy(savedElapsedMillis = -1), clock.copy(serverEpochSeconds = 0),
            clock.copy(savedBootCount = -1), clock.copy(savedElapsedMillis = 120_000L)
        ).forEach {
            assertEquals(0L, it.nowEpochSeconds(60_000L, 7))
            assertEquals(GateStateFreshness.MISSING, it.freshness(60_000L, 7, 12_000L))
        }
    }
}
